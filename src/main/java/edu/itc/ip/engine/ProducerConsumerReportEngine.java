package edu.itc.ip.engine;

import edu.itc.ip.ingest.CsvTransactionParser;
import edu.itc.ip.ingest.InvalidRowException;
import edu.itc.ip.ingest.TransactionParser;
import edu.itc.ip.model.MonthlyReport;
import java.nio.file.Path;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

/**
 * Producer-consumer ReportEngine backed by a bounded BlockingBuffer and poison pills.
 */
public final class ProducerConsumerReportEngine implements ReportEngine {
    private static final FileResult POISON = new FileResult("", null, List.of());

    private final TransactionParser parser = new CsvTransactionParser();
    private final int producers;
    private final int consumers;
    private final Supplier<BlockingBuffer<FileResult>> bufferFactory;

    record FileResult(String branch, BranchAccumulator totals, List<String> invalidRows) {}

    public ProducerConsumerReportEngine(int producers, int consumers, int bufferCapacity) {
        this(producers, consumers, () -> new BoundedBuffer<>(bufferCapacity));
    }

    public ProducerConsumerReportEngine(
            int producers,
            int consumers,
            Supplier<BlockingBuffer<FileResult>> bufferFactory) {
        if (producers <= 0 || consumers <= 0) {
            throw new IllegalArgumentException("producers and consumers must be positive");
        }
        this.producers = producers;
        this.consumers = consumers;
        this.bufferFactory = Objects.requireNonNull(bufferFactory, "bufferFactory");
    }

    @Override
    public MonthlyReport generate(YearMonth month, Path dataDir) {
        ConcurrentLinkedQueue<Path> queue = new ConcurrentLinkedQueue<>(MonthFiles.files(month, dataDir));
        BlockingBuffer<FileResult> buffer = bufferFactory.get();
        AtomicReference<Throwable> failure = new AtomicReference<>();
        Thread caller = Thread.currentThread();

        List<Thread> producerThreads = startProducers(queue, buffer, failure, caller);
        List<ConsumerState> consumerStates = new ArrayList<>(consumers);
        List<Thread> consumerThreads = startConsumers(buffer, consumerStates, failure, caller);

        try {
            joinAll(producerThreads);
            for (int c = 0; c < consumers; c++) {
                buffer.put(POISON);
            }
            joinAll(consumerThreads);
        } catch (InterruptedException e) {
            interruptAll(producerThreads);
            interruptAll(consumerThreads);
            if (failure.get() != null) {
                throw new IllegalStateException(failure.get());
            }
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }

        if (failure.get() != null) {
            throw new IllegalStateException(failure.get());
        }
        return assembleReport(month, consumerStates);
    }

    private List<Thread> startProducers(
            ConcurrentLinkedQueue<Path> queue,
            BlockingBuffer<FileResult> buffer,
            AtomicReference<Throwable> failure,
            Thread caller) {
        List<Thread> threads = new ArrayList<>(producers);
        for (int p = 0; p < producers; p++) {
            threads.add(Thread.ofPlatform().start(() -> runProducer(queue, buffer, failure, caller)));
        }
        return threads;
    }

    private void runProducer(
            ConcurrentLinkedQueue<Path> queue,
            BlockingBuffer<FileResult> buffer,
            AtomicReference<Throwable> failure,
            Thread caller) {
        try {
            for (Path file = queue.poll(); file != null; file = queue.poll()) {
                buffer.put(readFile(file));
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Throwable t) {
            if (failure.compareAndSet(null, t)) {
                caller.interrupt();
            }
        }
    }

    private List<Thread> startConsumers(
            BlockingBuffer<FileResult> buffer,
            List<ConsumerState> states,
            AtomicReference<Throwable> failure,
            Thread caller) {
        List<Thread> threads = new ArrayList<>(consumers);
        for (int c = 0; c < consumers; c++) {
            ConsumerState state = new ConsumerState();
            states.add(state);
            threads.add(Thread.ofPlatform().start(() -> runConsumer(buffer, state, failure, caller)));
        }
        return threads;
    }

    private void runConsumer(
            BlockingBuffer<FileResult> buffer,
            ConsumerState state,
            AtomicReference<Throwable> failure,
            Thread caller) {
        try {
            for (FileResult result = buffer.take(); result != POISON; result = buffer.take()) {
                state.branches
                        .computeIfAbsent(result.branch(), b -> new BranchAccumulator())
                        .merge(result.totals());
                state.invalidRows.addAll(result.invalidRows());
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Throwable t) {
            if (failure.compareAndSet(null, t)) {
                caller.interrupt();
            }
        }
    }

    private FileResult readFile(Path file) {
        String name = file.getFileName().toString();
        BranchAccumulator acc = new BranchAccumulator();
        List<String> invalid = new ArrayList<>();
        List<String> lines = MonthFiles.readLines(file);
        for (int i = 1; i < lines.size(); i++) {
            try {
                acc.add(parser.parse(lines.get(i)));
            } catch (InvalidRowException e) {
                invalid.add("invalid row " + name + ":" + (i + 1));
            }
        }
        return new FileResult(MonthFiles.branchOf(file), acc, invalid);
    }

    private MonthlyReport assembleReport(YearMonth month, List<ConsumerState> states) {
        Map<String, BranchAccumulator> branches = new TreeMap<>();
        List<String> invalidRows = new ArrayList<>();
        for (ConsumerState state : states) {
            state.branches.forEach((branch, acc) ->
                    branches.computeIfAbsent(branch, b -> new BranchAccumulator()).merge(acc));
            invalidRows.addAll(state.invalidRows);
        }
        List<String> sortedInvalid = invalidRows.stream().sorted().toList();
        return ReportAssembler.assemble(month, branches, sortedInvalid);
    }

    private static void joinAll(List<Thread> threads) throws InterruptedException {
        for (Thread t : threads) {
            t.join();
        }
    }

    private static void interruptAll(List<Thread> threads) {
        for (Thread t : threads) {
            t.interrupt();
        }
    }

    private static final class ConsumerState {
        final Map<String, BranchAccumulator> branches = new TreeMap<>();
        final List<String> invalidRows = new ArrayList<>();
    }
}
