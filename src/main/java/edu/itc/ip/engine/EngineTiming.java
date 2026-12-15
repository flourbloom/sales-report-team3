package edu.itc.ip.engine;

import edu.itc.ip.model.MonthlyReport;
import java.nio.file.Path;
import java.time.YearMonth;
import java.util.Arrays;

/** Compares sequential, pool, and shared-totals engines (one warm-up, five runs). */
public final class EngineTiming {
    private EngineTiming() {}

    public static void main(String[] args) {
        YearMonth month = args.length > 0
                ? YearMonth.parse(args[0]) : YearMonth.of(2026, 9);
        Path dataDir = args.length > 1 ? Path.of(args[1]) : Path.of("data");
        MonthlyReport expected = new SequentialReportEngine().generate(month, dataDir);
        System.out.println("month=" + month + " processors="
                + Runtime.getRuntime().availableProcessors());
        System.out.println("engine                 median ms   measured runs (ms)");
        SharedTotalsReportEngine shared = new SharedTotalsReportEngine();
        time("sequential", new SequentialReportEngine(), month, dataDir, expected);
        time("pool-8", new PoolReportEngine(8), month, dataDir, expected);
        time("shared-totals-8", shared, month, dataDir, expected);
        System.out.println("peak open files (SharedTotalsReportEngine): " + shared.peakOpenFiles());
    }

    private static void time(String label, ReportEngine engine, YearMonth month,
            Path dataDir, MonthlyReport expected) {
        engine.generate(month, dataDir); // warm-up
        long[] times = new long[5];
        for (int i = 0; i < times.length; i++) {
            long start = System.nanoTime();
            MonthlyReport actual = engine.generate(month, dataDir);
            times[i] = (System.nanoTime() - start) / 1_000_000;
            if (!expected.equals(actual)) {
                throw new AssertionError(label + " produced a different report");
            }
        }
        Arrays.sort(times);
        System.out.printf("%-22s %9d   %s%n", label, times[2], Arrays.toString(times));
    }
}
