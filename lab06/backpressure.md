# Lab-06 Challenge: Back-Pressure with `java.util.concurrent.Flow`

## Hardware & Environment

| Item | Value |
| --- | --- |
| CPU | AMD Ryzen 9 8945HS w/ Radeon 780M Graphics (8 physical cores, 16 logical CPUs) |
| RAM | 32 GB (31.3 GB usable) |
| OS | Microsoft Windows 11 Home Single Language (10.0.26300) |
| JDK | OpenJDK 25 (Temurin-25+36, 64-Bit Server VM) |
| Dataset | `data/` — month `2026-09`, 90 files, 5,000 rows/day, seed `42` (`449,905` valid rows, sequential revenue `4072992.59`) |

## Method

- Implementation: `edu.itc.salesreport.ingest.FlowIngestion` (`SubmissionPublisher` + `ParsingSubscriber` using `subscription.request(batch)` in `onSubscribe` and after processing/saving each batch in `onNext`).
- Simulated slow sink: `slowSave()` calls `Thread.sleep(1)` once per batch.
- Default parameters in `FlowIngestion.main`: `BATCH = 256`, publisher buffer `256`.
- `peak heap` sums `MemoryPoolMXBean.getPeakUsage().getUsed()` across all `HEAP` pools (so it can reflect multiple pool peaks rather than simultaneous live usage).
- `FlowIngestionTest` verifies exact revenue match against `SequentialReportEngine` and `maxBuffered <= 32 + 8` under `mvn -q verify`.

## Bounded (`flow`) vs Unbounded (`unbounded`)

| Mode | Heap | Rows | Revenue | Max Buffered | Wall (ms) | Peak Heap (MB) | Outcome |
| --- | --- | ---: | ---: | ---: | ---: | ---: | --- |
| `flow` | default | 449,905 | `4072992.59` | 288 | 4,187 | 304 | Completed |
| `unbounded` | default | 449,905 | `4072992.59` | 351,440 | 4,187 | 359 | Completed |
| `flow` | `-Xmx48m` | 449,905 | `4072992.59` | 288 | 4,319 | 45 | Completed |
| `unbounded` | `-Xmx48m` | — | — | — | — | — | Crashed (`OutOfMemoryError`) |

Raw `-Xmx48m` crash output for `unbounded`:

```text
Exception: java.lang.OutOfMemoryError thrown from the UncaughtExceptionHandler in thread "Thread-0"

Exception: java.lang.OutOfMemoryError thrown from the UncaughtExceptionHandler in thread "main"
```

### Key Observations

- Both modes run at roughly the same wall time (~4.2 s) under the default heap because the slow parser (`1 ms` sleep per 256-row batch) sets the pace.
- With `Flow`, `max buffered` stays strictly bounded at `288` rows regardless of dataset size or heap limit because `SubmissionPublisher.submit()` blocks the reader when the buffer is full.
- Without back-pressure (`unbounded`), the fast reader dumps rows into `ConcurrentLinkedQueue` unchecked, peaking at `351,440` buffered rows (~78% of the entire month) and exhausting a 48 MB heap with `OutOfMemoryError`.

## `BATCH` Size Experiment (`buffer = 256`, default heap)

| `buffer` | `BATCH` | Rows | Revenue | Max Buffered | Wall (ms) | Peak Heap (MB) |
| ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| 256 | 16 | 449,905 | `4072992.59` | 272 | 61,863 | 304 |
| 256 | 256 | 449,905 | `4072992.59` | 288 | 3,963 | 304 |
| 256 | 1024 | 449,905 | `4072992.59` | 288 | 1,370 | 304 |

- Smaller `BATCH` (`16`) triggers ~16× more `slowSave()` calls (`~28,119` vs `~1,758`), driving wall time up from ~4.0 s to ~61.9 s while keeping `max buffered` bounded at `272`.
- Larger `BATCH` (`1024`) triggers ~4× fewer `slowSave()` calls (`~440`), cutting wall time to `1,370 ms` with the same bounded `max buffered` (`288`).

## Publisher Buffer Size Experiment (`BATCH = 256`, default heap)

| `buffer` | `BATCH` | Rows | Revenue | Max Buffered | Wall (ms) | Peak Heap (MB) |
| ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| 64 | 256 | 449,905 | `4072992.59` | 72 | 4,037 | 300 |
| 256 | 256 | 449,905 | `4072992.59` | 288 | 3,963 | 304 |
| 1024 | 256 | 449,905 | `4072992.59` | 1,152 | 4,135 | 304 |

- Wall time stays flat (~4.0–4.1 s) across all three publisher buffer sizes because the bottleneck is the consumer's `slowSave()`, not the reader.
- Increasing the publisher buffer raises `max buffered` directly (`72` → `288` → `1,152`), trading extra in-flight memory for slightly larger slack between reader bursts and consumer drains without speeding up steady-state throughput.

## Why Dropping Rows When the Buffer Is Full Is Wrong for a Sales Report

Dropping rows under back-pressure silently corrupts financial data: every dropped CSV row represents a real customer transaction with revenue, discounts, receipt count, and category/product totals that vanish without failing the job. Unlike live metrics, video frames, or UI cursor events—where skipping stale samples is acceptable because a newer reading arrives immediately—a monthly sales report has a strict completeness invariant that totals must exactly match `SequentialReportEngine` (`4072992.59` here). Back-pressure via `submit()` blocking and `subscription.request(batch)` solves the memory problem by slowing the producer to match the consumer's pace while preserving every single row.

## Verification

- `mvn -q verify` passed (including `FlowIngestionTest#flowGivesTheSequentialTotalsWithABoundedBuffer`).
- Earlier teammate commit `fbc8d86` had left `BATCH = 16`, `buffer = 1024`, and used the static `BATCH` field inside `ParsingSubscriber.onSubscribe`/`onNext` instead of the `batch` instance field; all four were corrected before capturing the verified results above.
