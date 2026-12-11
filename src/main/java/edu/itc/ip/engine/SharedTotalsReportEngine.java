
package edu.itc.ip.engine;

import java.nio.file.Path;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import edu.itc.ip.ingest.CsvTransactionParser;
import edu.itc.ip.ingest.InvalidRowException;
import edu.itc.ip.ingest.TransactionParser;
import edu.itc.ip.model.MonthlyReport;

/** Processes one task per CSV while sharing one synchronized accumulator per branch. */
public final class SharedTotalsReportEngine implements ReportEngine {

    private static final int EXPECTED_FILES = 90;
    private static final int WORKERS = 8;
    private static final int MAX_OPEN_FILES = 4;
    private static final long TIMEOUT_SECONDS = 60;

    private final TransactionParser parser = new CsvTransactionParser();
    private final AtomicInteger peakOpenFiles = new AtomicInteger();

    /** Highest number of file reads active during the most recent generate call. */
    public int peakOpenFiles() {
        return peakOpenFiles.get();
    }

    @Override
    public MonthlyReport generate(YearMonth month, Path dataDir) {

        List<Path> files = MonthFiles.files(month, dataDir);

        if (files.size() != EXPECTED_FILES) {
            throw new IllegalStateException(
                    "Expected " + EXPECTED_FILES
                            + " CSV files but found " + files.size());
        }

        Map<String, SharedBranchTotals> branches =
                new ConcurrentHashMap<>();

        // Store invalid rows separately for each file.
        Map<Path, List<String>> invalidRowsByFile =
                new ConcurrentHashMap<>();

        CountDownLatch done = new CountDownLatch(EXPECTED_FILES);
        Semaphore filePermits = new Semaphore(MAX_OPEN_FILES);

        AtomicInteger openFiles = new AtomicInteger();
        AtomicReference<Throwable> failure = new AtomicReference<>();

        peakOpenFiles.set(0);

        ExecutorService pool =
                Executors.newFixedThreadPool(WORKERS);

        for (Path file : files) {
            pool.submit(() -> {
                boolean acquired = false;

                try {
                    filePermits.acquire();
                    acquired = true;

                    int currentlyOpen = openFiles.incrementAndGet();

                    peakOpenFiles.accumulateAndGet(
                            currentlyOpen, Math::max);

                    processFile(file, branches, invalidRowsByFile);

                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    failure.compareAndSet(null, e);

                } catch (Throwable t) {
                    failure.compareAndSet(null, t);

                } finally {
                    if (acquired) {
                        openFiles.decrementAndGet();
                        filePermits.release();
                    }

                    done.countDown();
                }
            });
        }

        pool.shutdown();

        try {
            if (!done.await(TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                pool.shutdownNow();
                throw new IllegalStateException(
                        "Timed out waiting for CSV tasks");
            }

            if (!pool.awaitTermination(
                    TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                pool.shutdownNow();
                throw new IllegalStateException(
                        "Worker pool did not terminate");
            }

        } catch (InterruptedException e) {
            pool.shutdownNow();
            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                    "Interrupted while waiting for CSV tasks", e);
        }

        Throwable problem = failure.get();

        if (problem != null) {
            throw new IllegalStateException(
                    "A CSV task failed", problem);
        }

        // Create branch snapshots in sorted branch order.
        Map<String, BranchAccumulator> snapshots = new TreeMap<>();

        branches.forEach((branch, totals) ->
                snapshots.put(branch, totals.snapshot()));

        // Combine invalid rows in the original CSV file order.
        List<String> sortedInvalid = new ArrayList<>();

        for (Path file : files) {
            List<String> fileErrors = invalidRowsByFile.get(file);

            if (fileErrors != null) {
                sortedInvalid.addAll(fileErrors);
            }
        }

        return ReportAssembler.assemble(
                month, snapshots, sortedInvalid);
    }

    private void processFile(
            Path file,
            Map<String, SharedBranchTotals> branches,
            Map<Path, List<String>> invalidRowsByFile) {

        String name = file.getFileName().toString();
        String branch = MonthFiles.branchOf(file);

        SharedBranchTotals totals = branches.computeIfAbsent(
                branch, ignored -> new SharedBranchTotals());

        List<String> lines = MonthFiles.readLines(file);

        // Each task owns its own error list.
        List<String> fileErrors = new ArrayList<>();

        for (int i = 1; i < lines.size(); i++) {
            try {
                totals.add(parser.parse(lines.get(i)));

            } catch (InvalidRowException e) {
                fileErrors.add(
                        "invalid row " + name + ":" + (i + 1));
            }
        }

        invalidRowsByFile.put(file, fileErrors);
    }
}
