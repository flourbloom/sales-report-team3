# Lab-06 · Concept of Multitasking

Team 3 · branch `lab-06` · JDK 25 · Maven 3.9 · JUnit 6.1.3  
Package root: `edu.itc.salesreport`

## Files of this lab

### Written reports & artifacts (`lab06/`)

| File                                  | Task      | Content                                                                                                       |
| ------------------------------------- | --------- | ------------------------------------------------------------------------------------------------------------- |
| `lab06/checklist.md`                  | Setup     | Team task assignments, status checklist, and Mermaid dependency graph                                         |
| `lab06/observations.md`               | 1         | PID/PPID, Java vs OS thread counts (`pool` vs `virtual`), Task Manager metrics, and answers (a)–(c)           |
| `lab06/thread-dump.txt`               | 1         | Full `jcmd <pid> Thread.print` dump captured during a 60 s `ObserveRun pool` execution                        |
| `lab06/io-results.md`                 | 2         | Waiting-work benchmark (`SlowStorage`, 900 pages × 20 ms), Run 1 & Run 2 tables, throughput chart, analysis   |
| `lab06/cpu-results.md`                | 3         | Computing-work benchmark (`pool-1`..`pool-128` & `virtual` on `data-big`), `-XX:+UseParallelGC`, pool choice  |
| `lab06/process-run.md`                | 4         | `WorkerMain` exit codes (`0`, `1`, `2`, `3`), `ProcessReportEngine` run, `WORKER_FAIL` & `WORKER_HANG` drills |
| `lab06/comparison.md`                 | 5.1       | 4-model comparison (`sequential`, `pool-12`, `virtual`, `process`), crash table, `0.1%` CPU & cold-JVM notes  |
| `lab06/adr-006-multitasking-model.md` | 5.2       | ADR-006 selecting multitasking models for 5 report-system parts with `lab06/` numeric citations               |
| `lab06/backpressure.md`               | Challenge | `Flow` bounded back-pressure vs `unbounded` queue under default heap and `-Xmx48m`, `BATCH`/buffer sweep      |
| `lab06/README.md`                     | 5.2       | This file: Lab-06 file inventory, reused inputs, run commands, and change log                                 |

### Main Java source (`src/main/java/edu/itc/salesreport/`)

| File                                                                                                                                              | Task       | Content                                                                                                                 |
| ------------------------------------------------------------------------------------------------------------------------------------------------- | ---------- | ----------------------------------------------------------------------------------------------------------------------- |
| `model/SaleTransaction.java`, `BranchSummary.java`, `MonthlyReport.java`, `ProductTotal.java`, `PaymentMethod.java`                               | T0 (Kit A) | Immutable domain records and payment-method enum                                                                        |
| `ingest/TransactionParser.java`, `CsvTransactionParser.java`, `InvalidRowException.java`, `SalesDataGenerator.java`                               | T0 (Kit A) | CSV row parser and deterministic synthetic dataset generator (`data/`, `data-big/`)                                     |
| `engine/ReportEngine.java`, `SequentialReportEngine.java`, `PoolReportEngine.java`, `BranchTotals.java`, `DataFiles.java`, `ReportAssembler.java` | T0 (Kit A) | Sequential baseline and fixed-pool report engines, per-file aggregation, and monthly assembly                           |
| `engine/ExecutorReportEngine.java`, `CpuMeter.java`, `SlowStorage.java`, `Stats.java`, `ReportCheck.java`                                         | T0 (Kit B) | Pluggable-executor engine, JVM CPU meter, 20 ms/page slow-storage simulator, median/percentile, verifier                |
| `engine/ObserveRun.java`                                                                                                                          | 1          | Repeated report runner printing PID, parent PID, thread counts, and total CPU time for inspection                       |
| `engine/IoBenchmark.java`                                                                                                                         | 2          | Waiting-work benchmark across `pool-4`, `pool-16`, `pool-64`, `pool-256`, and `virtual`                                 |
| `engine/CpuBenchmark.java`                                                                                                                        | 3          | Computing-work benchmark across `pool-1`..`pool-128` and `virtual` on `data-big`                                        |
| `ipc/SummaryLine.java`                                                                                                                            | 4          | `SUMMARY\|...` single-line stdout formatter and parser for parent-worker IPC                                            |
| `ipc/WorkerMain.java`                                                                                                                             | 4          | Child JVM worker for one branch with structured exit codes and `WORKER_FAIL` / `WORKER_HANG` drills                     |
| `ipc/ProcessReportEngine.java`                                                                                                                    | 4          | Parent engine running one `WorkerMain` child process per branch with timeout and virtual-thread pipe readers            |
| `ipc/ModelComparison.java`                                                                                                                        | 5.1        | Side-by-side benchmark of `sequential`, `pool-<cores>`, `virtual`, and `process` on `data-big`                          |
| `ingest/FlowIngestion.java`                                                                                                                       | Challenge  | Reactive `java.util.concurrent.Flow` bounded ingestion (`SubmissionPublisher` + `ParsingSubscriber`) vs unbounded queue |

### Tests (`src/test/java/`)

| File                                                         | Task      | Content                                                                                              |
| ------------------------------------------------------------ | --------- | ---------------------------------------------------------------------------------------------------- |
| `edu/itc/salesreport/engine/EnginesMatchSequentialTest.java` | T0        | Verifies `PoolReportEngine(cores)` and virtual-thread `ExecutorReportEngine` match sequential totals |
| `edu/itc/ipc/ProcessReportEngineTest.java`                   | 4         | Verifies `SummaryLine` round-trip, `ProcessReportEngine` parity, crash isolation, and hang timeout   |
| `edu/itc/salesreport/ingest/FlowIngestionTest.java`          | Challenge | Verifies `FlowIngestion.withFlow` matches sequential revenue with bounded `maxBuffered <= 32 + 8`    |

## Inputs reused

| Input                                                                                                        | From            | Commit or tag                                                       |
| ------------------------------------------------------------------------------------------------------------ | --------------- | ------------------------------------------------------------------- |
| `model` records, `CsvTransactionParser`, `TransactionParser`, `InvalidRowException`, `SalesDataGenerator`    | Lab-02 / Lab-03 | `kit A` (added in `05505cc`; earlier tags `lab-02`, `lab-03-task5`) |
| `ReportEngine`, `SequentialReportEngine`, `PoolReportEngine`, `BranchTotals`, `DataFiles`, `ReportAssembler` | Lab-04          | `kit A` (added in `05505cc`)                                        |
| `ExecutorReportEngine`, `CpuMeter`, `SlowStorage`, `Stats`, `ReportCheck`, `EnginesMatchSequentialTest`      | Lab-06 starter  | `kit B` (added in `05505cc`)                                        |
| UI responsiveness measurements (`FxBackgroundJobs` vs `CallerThreadJobs`, `lab03/measurements.md`)           | Lab-03          | `lab-03-task5` (cited alongside `lab06/` in `ADR-006`)              |
| `pom.xml` (JDK 25, JUnit Jupiter `6.1.3`, Surefire `3.5.3`) and `.gitignore` (`data*/`)                      | Lab-05          | `69e24fc`, updated in `05505cc`                                     |

## How to run

```powershell
# Run full JUnit test suite
mvn -q verify

# Task 1: Observe processes & threads
java -cp target/classes edu.itc.salesreport.engine.ObserveRun pool 60 data-big

# Task 2: Waiting-work (I/O) benchmark
foreach ($m in 'pool-4','pool-16','pool-64','pool-256','virtual') {
    java -cp target/classes edu.itc.salesreport.engine.IoBenchmark $m data
}

# Task 3: Computing-work (CPU) benchmark
java -cp target/classes edu.itc.salesreport.engine.CpuBenchmark data-big

# Task 4: One worker process per branch
java -cp target/classes edu.itc.salesreport.ipc.ProcessReportEngine data

# Task 5.1: Four-model comparison (hiding worker stderr log lines)
java -cp target/classes edu.itc.salesreport.ipc.ModelComparison data-big 2>$null

# Challenge: Flow back-pressure vs unbounded under tight heap
java -Xmx48m -cp target/classes edu.itc.salesreport.ingest.FlowIngestion flow data
```

## Change log

| Date       | Author(s)                       | Change                                                                                                                                                                       |
| ---------- | ------------------------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| 2026-12-24 | Seavhong CHEA                   | T0: initialize `lab06/`, ignore `data*/`, add Kit A & Kit B `edu.itc.salesreport` baseline (`e851d2d`, `05505cc`)                                                            |
| 2026-12-24 | Seavhong CHEA                   | T3: add `CpuBenchmark` and `lab06/cpu-results.md` (`bb1f774`)                                                                                                                |
| 2026-12-24 | Pi Sereyvathanak, Seavhong CHEA | Challenge: add `FlowIngestion`, `FlowIngestionTest`, and `lab06/backpressure.md` (`fbc8d86`, `b237e8e`, `8d8668f`)                                                           |
| 2026-12-24 | Kiv Sovannlyda                  | T1 & T4: add `ObserveRun`, `thread-dump.txt`, `observations.md`, `SummaryLine`, `WorkerMain`, `ProcessReportEngine`, `ProcessReportEngineTest`, `process-run.md` (`3139ddf`) |
| 2026-12-24 | Pav Ratana                      | T2 & T5.1: add `IoBenchmark`, `ModelComparison`, `io-results.md`, and `comparison.md` (`e0cb815`)                                                                            |
| 2026-12-26 | Pi Sereyvathanak                | T5.2 (and T2/T5.1 tables): populate measured runs in `io-results.md` & `comparison.md`, write `adr-006-multitasking-model.md` and `README.md`                                |
