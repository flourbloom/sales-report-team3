# Lab-06 Challenge: Back-Pressure with `java.util.concurrent.Flow`

## Dataset & Method

- Dataset: `data/` — month `2026-09`, 90 files, 5,000 rows/day, seed `42` (`449,905` valid rows, sequential revenue `4072992.59`).
- Implementation: `edu.itc.salesreport.ingest.FlowIngestion` (`SubmissionPublisher` + `ParsingSubscriber` using `subscription.request(batch)` in `onSubscribe` and after processing/saving each batch in `onNext`).
- Simulated slow sink: `slowSave()` calls `Thread.sleep(1)` once per batch.
- Default parameters in `FlowIngestion.main`: `BATCH = 256`, publisher buffer `256`.
- `peak heap` sums `MemoryPoolMXBean.getPeakUsage().getUsed()` across all `HEAP` pools (so it can reflect multiple pool peaks rather than simultaneous live usage).
- `FlowIngestionTest` verifies exact revenue match against `SequentialReportEngine` and `maxBuffered <= 32 + 8` under `mvn -q verify`.

## Bounded (`flow`) vs Unbounded (`unbounded`)

Results from PiVathanak's runs (`fbc8d86`), with the `-Xmx48m` `unbounded` crash verified separately:

| Mode | Heap | Rows | Revenue | Max Buffered | Wall (ms) | Peak Heap (MB) | Outcome |
| --- | --- | ---: | ---: | ---: | ---: | ---: | --- |
| `flow` | default | 449,905 | `4072992.59` | 288 | 14,675 | 163 | Completed |
| `unbounded` | default | 449,905 | `4072992.59` | 330,704 | 4,718 | 314 | Completed |
| `flow` | `-Xmx48m` | 449,905 | `4072992.59` | 288 | 4,355 | 45 | Completed |
| `unbounded` | `-Xmx48m` | — | — | — | — | — | Crashed (`OutOfMemoryError`) |

Raw `-Xmx48m` crash output for `unbounded`:

```text
Exception: java.lang.OutOfMemoryError thrown from the UncaughtExceptionHandler in thread "Thread-0"

Exception: java.lang.OutOfMemoryError thrown from the UncaughtExceptionHandler in thread "main"
```

### Key Observations

- With `Flow`, `max buffered` stays strictly bounded at `288` rows regardless of dataset size or heap limit because `SubmissionPublisher.submit()` blocks the reader when the buffer is full.
- Without back-pressure (`unbounded`), the fast reader dumps rows into `ConcurrentLinkedQueue` unchecked, peaking at `330,704` buffered rows (~73.5% of the entire month) and exhausting a 48 MB heap with `OutOfMemoryError`.
- Under the default heap, `flow` ran slower (`14,675 ms`) than `unbounded` (`4,718 ms`) on that single run; under `-Xmx48m`, `flow` completed in `4,355 ms` with `peak heap=45 MB`, matching the expected ~4 s pace set by `slowSave()`.

## `BATCH` and Publisher Buffer Experiments

### Recorded run (`buffer = 1024`, `BATCH = 16`, PiVathanak `fbc8d86`)

| `buffer` | `BATCH` | Rows | Revenue | Max Buffered | Wall (ms) | Peak Heap (MB) |
| ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| 1024 | 16 | 449,905 | `4072992.59` | 1,040 | 75,027 | 162 |

- Smaller `BATCH` (`16`) triggers ~16× more `slowSave()` calls (`~28,119` vs `~1,758`), driving wall time up sharply to `75,027 ms`.
- Increasing the publisher buffer to `1024` allows `max buffered` to rise to `1,040` (`1,024 + 16`) while keeping memory bounded.

### Supplemental runs (`buffer` and `BATCH` variation)

| `buffer` | `BATCH` | Rows | Revenue | Max Buffered | Wall (ms) | Peak Heap (MB) |
| ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| 256 | 16 | 449,905 | `4072992.59` | 272 | 61,863 | 304 |
| 256 | 256 | 449,905 | `4072992.59` | 288 | 3,963 | 304 |
| 256 | 1024 | 449,905 | `4072992.59` | 288 | 1,370 | 304 |
| 64 | 256 | 449,905 | `4072992.59` | 72 | 4,037 | 300 |
| 1024 | 256 | 449,905 | `4072992.59` | 1,152 | 4,135 | 304 |

- Larger `BATCH` (`1024`) triggers ~4× fewer `slowSave()` calls (`~440`), cutting wall time to `1,370 ms` with the same bounded `max buffered` (`288`).
- Varying the publisher `buffer` (`64` → `256` → `1024`) leaves wall time flat (~4.0–4.1 s) because the slow parser sets the pace, while `max buffered` scales directly with the buffer (`72` → `288` → `1,152`).

## Why Dropping Rows When the Buffer Is Full Is Wrong for a Sales Report

Dropping rows under back-pressure silently corrupts financial data: every dropped CSV row represents a real customer transaction with revenue, discounts, receipt count, and category/product totals that vanish without failing the job. Unlike live metrics, video frames, or UI cursor events—where skipping stale samples is acceptable because a newer reading arrives immediately—a monthly sales report has a strict completeness invariant that totals must exactly match `SequentialReportEngine` (`4072992.59` here). Back-pressure via `submit()` blocking and `subscription.request(batch)` solves the memory problem by slowing the producer to match the consumer's pace while preserving every single row.

## Verification

- `mvn -q verify` passed (including `FlowIngestionTest#flowGivesTheSequentialTotalsWithABoundedBuffer`).
- Earlier commit `fbc8d86` had left `BATCH = 16`, `buffer = 1024`, and used the static `BATCH` field inside `ParsingSubscriber.onSubscribe`/`onNext` instead of the `batch` instance field; all four were corrected in `FlowIngestion.java`.
