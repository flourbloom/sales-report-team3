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

Run the timing comparison on the lab machine after the test passes:

```bash
mvn -q -DskipTests package
java -cp target/classes edu.itc.ip.engine.EngineTiming 2026-09 data
```

`EngineTiming` performs one warm-up and five measured runs for the sequential,
Lab-04 pool, and shared-totals engines. It checks every report against the
sequential oracle and prints the median and all measured times. Record the
actual output below; do not estimate or invent timing values.

| Engine | Median (ms) | Five measured runs (ms) |
|---|---:|---|
| Sequential | _run on your machine_ | _paste output_ |
| Pool (8 workers) | _run on your machine_ | _paste output_ |
| Shared totals (8 workers) | _run on your machine_ | _paste output_ |

## Synchronization experiment

As a deliberate negative test, temporarily remove `synchronized` from
`SharedBranchTotals.add` (and keep the same shared instance per branch). Run
`mvn -q -Dtest=SharedTotalsReportEngineTest test`. The stress test should
expose lost updates by producing a report different from the sequential
oracle. Restore synchronization before committing.
