# Task 4: Shared concurrent report engine

## Design

`SharedTotalsReportEngine` submits one worker task for each September CSV file
(90 tasks) to an eight-thread executor. A `ConcurrentHashMap` creates exactly
one `SharedBranchTotals` per branch. Every task for a branch updates that same
object. `SharedBranchTotals.add` and `snapshot` are synchronized instance
methods, so all access to its mutable `BranchAccumulator` uses the same
monitor. The report is assembled only after all worker tasks have completed.

A `Semaphore(4)` is acquired before reading a CSV and released in `finally`.
The engine tracks active reads and records the peak, which must never exceed
four. A `CountDownLatch(90)` is decremented in each task's `finally` block,
including when a task fails. The caller waits for at most 60 seconds. Invalid
rows are collected in a concurrent queue and sorted before report assembly.

## Correctness stress test

`SharedTotalsReportEngineTest` generates the deterministic 50-rows-per-file
dataset, obtains the sequential report as the oracle, and compares the full
`MonthlyReport` record over 50 shared-engine runs. Every run also asserts that
`peakOpenFiles()` is at most four.

Run with:

```bash
mvn -q -Dtest=SharedTotalsReportEngineTest test
```

## Timing

CPU: AMD Ryzen 9 8945HS w/ Radeon 780M Graphics (8 cores / 16 logical processors), JDK 25.

Run the timing comparison on the lab machine after the test passes (`2000` rows per file, `180,000` rows across 90 files):

```bash
java -cp target/classes edu.itc.ip.engine.EngineTiming 2026-09 data/rows-2000
```

| Engine | Median (ms) | Five measured runs (ms) |
|---|---:|---|
| Sequential | 127 | [124, 124, 127, 133, 149] |
| Pool (8 workers) | 31 | [27, 29, 31, 35, 37] |
| Shared totals (8 workers) | 80 | [75, 78, 80, 81, 85] |

Peak open files (`SharedTotalsReportEngine`): **4** (limit enforced by `Semaphore(4)`).

### PoolReportEngine vs. SharedTotalsReportEngine

`PoolReportEngine` (no sharing) is faster (median 31 ms vs. 80 ms) because each file task accumulates into its own private `BranchAccumulator` with zero lock contention and no `Semaphore(4)` throttling on concurrent file reads, merging only 90 small summaries once on the main thread. `SharedTotalsReportEngine` forces every row update for the same branch to acquire `SharedBranchTotals`'s monitor and limits concurrent file reads to 4 permits. You would still choose a shared, locked total when memory is constrained (avoiding many per-task accumulators on huge datasets), when live/incremental totals must be observed while workers are still running, or when updates must be reflected immediately across threads under a bounded resource limit.

## Synchronization experiment

Removing `synchronized` from `SharedBranchTotals.add` and running `mvn -Dtest=SharedTotalsReportEngineTest test` immediately fails with a race inside `BranchAccumulator`'s unguarded `HashMap`:

```text
[ERROR] Tests run: 1, Failures: 0, Errors: 1, Skipped: 0, Time elapsed: 0.362 s <<< FAILURE! -- in edu.itc.ip.engine.SharedTotalsReportEngineTest
[ERROR] edu.itc.ip.engine.SharedTotalsReportEngineTest.sharedEngineMatchesSequentialAcrossFiftyRunsAndLimitsOpenFiles(Path) -- Time elapsed: 0.340 s <<< ERROR!
java.lang.IllegalStateException: A CSV task failed
	at edu.itc.ip.engine.SharedTotalsReportEngine.generate(SharedTotalsReportEngine.java:129)
	at edu.itc.ip.engine.SharedTotalsReportEngineTest.sharedEngineMatchesSequentialAcrossFiftyRunsAndLimitsOpenFiles(SharedTotalsReportEngineTest.java:24)
Caused by: java.util.ConcurrentModificationException
	at java.base/java.util.HashMap.merge(HashMap.java:1394)
	at edu.itc.ip.engine.BranchAccumulator.add(BranchAccumulator.java:37)
	at edu.itc.ip.engine.SharedBranchTotals.add(SharedBranchTotals.java:11)
```

Restoring `synchronized` on `SharedBranchTotals.add` makes all 50 runs pass cleanly.
