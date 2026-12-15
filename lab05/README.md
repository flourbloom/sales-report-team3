
# Lab-05 – Threads communication and synchronization

Team 3 · branch `lab-05` · JDK 25 · Maven 3.9 · JUnit 6.1.3
Root package: `edu.itc.ip` (instead of `edu.itc.salesreport`).

## Files of this lab

### Code (`src/main/java/edu/itc/ip/engine/`)

| Path                                  | Task      | Purpose                                                                  |
| ------------------------------------- | --------- | ------------------------------------------------------------------------ |
| `MonthFiles.java`                   | Setup     | Lists and reads the month's CSV files.                                   |
| `ReportAssembler.java`              | Setup     | Turns branch totals into a `MonthlyReport`.                            |
| `../RunningTotals.java`             | 1         | Interface for live chain totals.                                         |
| `../UnsafeRunningTotals.java`       | 1         | Totals with no guard (broken on purpose).                                |
| `LostUpdateExperiment.java`         | 1–3      | Runs one totals version many times and counts wrong runs.                |
| `SynchronizedRunningTotals.java`    | 2         | Fix 1: one `synchronized (this)` lock.                                 |
| `AtomicRunningTotals.java`          | 3         | Fix 2: `LongAdder`, `AtomicReference`, `ConcurrentHashMap.merge`.  |
| `TotalsTiming.java`                 | 3         | Times sync vs atomic with 1, 2, 4, 8 threads (warm-up + median of 5).    |
| `SharedBranchTotals.java`           | 4         | Thread-safe wrapper around `BranchAccumulator`.                        |
| `SharedTotalsReportEngine.java`     | 4         | One task per file, shared totals, `CountDownLatch` + `Semaphore(4)`. |
| `EngineTiming.java`                 | 4         | Times sequential, pool and shared engines.                               |
| `BranchLedger.java`                 | 5         | Revenue of one branch, guarded by `this`.                              |
| `RevenueCorrections.java`           | 5         | Moves revenue between ledgers with a global lock order.                  |
| `DeadlockDemo.java`                 | 5         | Two clerks: `broken` deadlocks, `fixed` finishes.                    |
| `BlockingBuffer.java`               | Challenge | Small `put`/`take` interface.                                        |
| `BoundedBuffer.java`                | Challenge | Blocking queue with `wait`/`notifyAll`.                              |
| `ConditionBuffer.java`              | Challenge | Blocking queue with `ReentrantLock` + `notFull`/`notEmpty`.        |
| `ProducerConsumerReportEngine.java` | Challenge | Lab-04 producer-consumer engine using our own buffer.                    |
| `../Main.java`                      | Extra     | Small synchronized counter demo (two cashier threads).                   |

### Tests (`src/test/java/edu/itc/ip/engine/`)

| Path                                      | Task      | Purpose                                                    |
| ----------------------------------------- | --------- | ---------------------------------------------------------- |
| `RunningTotalsTest.java`                | 2, 3      | Sync and atomic totals: 50 runs, 8 threads, 0 wrong.       |
| `SharedTotalsReportEngineTest.java`     | 4         | 50 runs equal the sequential report, peak open files ≤ 4. |
| `RevenueCorrectionsTest.java`           | 5         | Opposite moves finish in 10 s and keep the sum 2000.00.    |
| `BoundedBufferTest.java`                | Challenge | 4 producers, 4 consumers, every item arrives once (×10).  |
| `ProducerConsumerReportEngineTest.java` | Challenge | Producer-consumer engine equals the sequential report.     |
| `SequentialReportEngineTest.java`       | Setup     | Baseline smoke test of the oracle.                         |

### Written work (`lab05/`)

| Path                  | Task      | Purpose                                                        |
| --------------------- | --------- | -------------------------------------------------------------- |
| `lost-update.md`    | 1         | CPU line, four runs, T1 / T2 timeline.                         |
| `fixes.md`          | 2, 3      | Wrong-lock and volatile results, get + put trap, timing table. |
| `engine.md`         | 4         | Failure without the lock, timing table, peak open files.       |
| `deadlock-dump.txt` | 5         | `jcmd <pid> Thread.print` output.                            |
| `deadlock.md`       | 5         | Who holds which lock, who waits, the fix.                      |
| `guarded-by.md`     | 5         | One row per shared changing field.                             |
| `challenge.md`      | Challenge | Why `while`, why `notifyAll`, why `signal` is enough.    |
| `README.md`         | 5         | This file.                                                     |

## Inputs reused from earlier labs

| Input                                                                                     | Source                                                                                |
| ----------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------- |
| Maven project, model records, parser, data generator                                      | Lab-03 branch `origin/lab-03` (commit `025c816`), moved to package `edu.itc.ip` |
| `SequentialReportEngine`, `PoolReportEngine`, `BranchAccumulator`, `ReportEngine` | Fallback kit, added in commit `be6caae` ("init")                                    |
| `MonthFiles`, `ReportAssembler`                                                       | Lab-05 kit, commit `be6caae`                                                        |
| Timing method (1 warm-up, 5 runs, median)                                                 | Given in `TotalsTiming` / `EngineTiming`                                          |

## How to run

```bash
mvn -q verify
java -cp target/classes edu.itc.ip.engine.LostUpdateExperiment sync 20 8 50
java -cp target/classes edu.itc.ip.engine.LostUpdateExperiment atomic 20 8 50
java -cp target/classes edu.itc.ip.engine.EngineTiming 2026-09 data/rows-2000
java -cp target/classes edu.itc.ip.engine.DeadlockDemo
```

## Change log

| Date       | Who              | What                                                                                                      |
| ---------- | ---------------- | --------------------------------------------------------------------------------------------------------- |
| 2026-12-10 | Seavhong CHEA    | Setup: init with Lab-05 kit, JUnit 6.1.3, baseline test (`be6caae`, `42d9669`, `fd3e331`)           |
| 2026-12-10 | Seavhong CHEA    | Task 1: lost update (`dfd73e1`)                                                                         |
| 2026-12-10 | Kiv Sovannlyda   | Task 2: synchronized totals (`4412a54`)                                                                 |
| 2026-12-10 | Seavhong CHEA    | Challenge: BoundedBuffer, ConditionBuffer, producer-consumer engine (`a16a0c6`, `b619215`)            |
| 2026-12-11 | Pi SereyVathanak | Task 3: atomic totals and timing, merge of challenge (`f299df6`, `dc2eff9`, `3510547`, `98c8f8c`) |
| 2026-12-11 | PAV Ratana       | Task 4: SharedTotalsReportEngine + stress test                                                            |
| 2026-12-11 | Pav Ratana       | Task 5: deadlock dump, ordered `move`, guarded-by, README                                               |
