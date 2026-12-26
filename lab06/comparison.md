# Lab-06 Task 5.1: Model Comparison (`ModelComparison`)

## 1. Measurement Method

This benchmark compares four multitasking models executing the exact same monthly report aggregation (`2026-09`) on `data-big` (3 branches × 30 days = 90 CSV files, 20,000 rows/branch/day ≈ 1.8 million rows, chain revenue `16319000.54`):

1. **`sequential`** — `SequentialReportEngine` (1 thread reading and parsing all 90 files one after another).
2. **`pool-12`** — `PoolReportEngine(12)` (fixed platform thread pool sized to `Runtime.getRuntime().availableProcessors() = 12`, one task per day file).
3. **`virtual`** — `ExecutorReportEngine(Executors::newVirtualThreadPerTaskExecutor)` (one virtual thread per day file, 90 virtual threads per report).
4. **`process`** — `ProcessReportEngine` (spawns 3 child `WorkerMain` JVM processes — one per branch `PNH`, `REP`, `BTB` — and merges their `SUMMARY|...` stdout lines).

Command (run twice in fresh parent JVMs, redirecting worker stderr logs):

```powershell
java -cp target/classes edu.itc.salesreport.ipc.ModelComparison data-big 2>$null
```

For every model inside each run:

- Reset `ThreadMXBean.resetPeakThreadCount()`.
- Execute **1 warm-up run** (`run == 0`) followed by **5 measured runs** (`run == 1..5`).
- Check every run (including warm-up) against `SequentialReportEngine` via `ReportCheck.requireSameTotals(expected, report)`.
- Report the **median** wall time (`Stats.median`), **speed-up** relative to `sequential`, average parent-JVM **CPU utilisation** (`CpuMeter`), and **peak Java thread count** (`ThreadMXBean.getPeakThreadCount()`).

## 2. Hardware and Environment

- **CPU:** 13th Gen Intel(R) Core(TM) i5-13420H
- **Physical cores:** 8 (4 Performance + 4 Efficient)
- **Logical CPUs:** 12
- **RAM:** 16 GB (15.6 GB usable)
- **OS:** Windows 11 (64-bit, build `10.0.26300`)
- **JDK:** Oracle JDK 25.0.4 (`25.0.4+7-LTS-189`, 64-Bit HotSpot Server VM)
- **Maven:** Apache Maven 3.9.12

## 3. Results - Run 1

```text
model        median ms  speed-up  cpu %  peak threads
sequential        1343     1.00x   12.0             7
pool-12            525     2.56x   79.3            19
virtual            595     2.26x   78.8            20
process           1595     0.84x    0.1            20
```

| Model        | Median (ms) | Speed-up | CPU (%) | Peak threads |
| ------------ | ----------: | -------: | ------: | -----------: |
| `sequential` |        1343 |    1.00x |    12.0 |            7 |
| `pool-12`    |         525 |    2.56x |    79.3 |           19 |
| `virtual`    |         595 |    2.26x |    78.8 |           20 |
| `process`    |        1595 |    0.84x |     0.1 |           20 |

## 4. Results - Run 2

```text
model        median ms  speed-up  cpu %  peak threads
sequential        1421     1.00x   12.3             7
pool-12            479     2.97x   83.4            19
virtual            553     2.57x   82.1            20
process           1347     1.05x    0.1            20
```

| Model        | Median (ms) | Speed-up | CPU (%) | Peak threads |
| ------------ | ----------: | -------: | ------: | -----------: |
| `sequential` |        1421 |    1.00x |    12.3 |            7 |
| `pool-12`    |         479 |    2.97x |    83.4 |           19 |
| `virtual`    |         553 |    2.57x |    82.1 |           20 |
| `process`    |        1347 |    1.05x |     0.1 |           20 |

## 5. Crash in One Branch

| Model        | Uncaught exception / crash in one branch task | `System.exit(1)` or native crash (segfault) in one branch |
| ------------ | --------------------------------------------- | --------------------------------------------------------- |
| `sequential` | Throws immediately on the `main` thread while processing the failing branch; remaining branches never run and no report is returned. | Terminates the entire JVM immediately (`exit code 1`); remaining branches never run and any hosting app/UI dies with it. |
| `pool-12`    | Only that task's `Future` fails; sibling tasks on the other 11 pool threads can finish, and `f.get()` wraps the cause in `ExecutionException` → `IllegalStateException` (`PoolReportEngine`). The JVM stays alive. | Terminates the **entire JVM process immediately** because all pool threads share one OS process; `REP`, `BTB`, and the caller die at once. |
| `virtual`    | Same as `pool-12`: the virtual thread fails its `Future`, `f.get()` throws `ExecutionException` → `IllegalStateException` (`ExecutorReportEngine`), and the JVM stays alive. | Terminates the **entire JVM process immediately**; virtual threads share the same OS process and carrier pool, so there is zero process isolation. |
| `process`    | **Isolated to that child JVM** (Task 4 drill, `process-run.md`): with `WORKER_FAIL=PNH`, child PID `24740` exited with `exit code 1`, while `REP` (PID `34572`, revenue `1357597.86`) and `BTB` (PID `14080`, revenue `1359435.98`) both completed with `exit 0` in `392 ms`. `runWorkers` preserves partial results; `generate` throws cleanly in the parent without crashing the parent JVM. | **Still isolated to that child JVM**: `System.exit(1)` or a native C/JNI segfault only kills that child OS process (returning a non-zero exit code to `p.waitFor`), while sibling workers and the parent JVM keep running normally. |

## 6. Explanation of Two Surprising Numbers

### A. Why does the `process` model show almost `0 %` CPU (`0.1 %`)?

`CpuMeter` calls `OperatingSystemMXBean.getProcessCpuTime()`, which measures the CPU time of **this (parent) JVM process only** (`ModelComparison`). In `ProcessReportEngine`, the parent JVM does almost no computation: it launches three child `java` processes via `ProcessBuilder`, blocks in `p.waitFor(...)`, reads three `SUMMARY|...` lines from stdout pipes on virtual reader threads, and adds three `BranchSummary` records together. Nearly 100% of the CSV reading, `BigDecimal` parsing, hash-map aggregation, and garbage collection happens inside the **three child `WorkerMain` OS processes**, whose CPU time is tracked under their own PIDs by Windows and is **invisible** to the parent's `getProcessCpuTime()`.

### B. Why is the `process` model (`1595 ms` / `1347 ms`) slower than `pool-12` (`525 ms` / `479 ms`)?

1. **Fewer threads doing the work (3 threads total vs 12 threads):** Each `WorkerMain` process uses **only 1 application thread (`main`)** to loop sequentially through its branch's 30 CSV files (`for (Path file : files) totals.merge(...)`). Even with 3 worker processes running in parallel (`PNH`, `REP`, `BTB`), at most **3 cores** are parsing CSV rows at once. By contrast, `pool-12` submits all 90 day-file tasks to a **12-thread pool**, keeping all 12 logical CPUs busy (`79.3–83.4 %` CPU).
2. **Every child JVM is completely cold (no JIT warm-up + startup cost):** In `pool-12` (and `virtual`), all 6 iterations (1 warm-up + 5 measured runs) execute inside **one long-lived, warm JVM** where hot methods (`CsvTransactionParser.parse`, `BranchTotals.accept`, `BigDecimal` arithmetic) are already C2-JIT-compiled after run 0. In `process`, **every single `generate()` call spawns 3 brand-new child JVMs from scratch** (18 child JVMs per `ModelComparison` execution). Warming up the parent JVM does nothing for a newly spawned child process: every child pays Windows process-creation overhead, JVM bootstrap, class loading, and starts **cold** in interpreter/tier-1 compilation before exiting right after its 30 files, plus a small stdout `SummaryLine` formatting/parsing cost.

*(Note on `Peak threads = 20` for `process`: `ModelComparison` runs all four engines sequentially in one JVM; the ForkJoin carrier threads spawned during the preceding `virtual` phase remain alive in the parent JVM when `resetPeakThreadCount()` resets the peak floor to the current live thread count.)*
