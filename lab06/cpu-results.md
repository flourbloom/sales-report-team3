# Lab-06 Task 3: Computing Work Benchmark (`CpuBenchmark`)

## Hardware & Environment

| Property | Value |
| --- | --- |
| CPU | AMD Ryzen 9 8945HS w/ Radeon 780M Graphics |
| Physical cores | 8 |
| Logical CPUs | 16 |
| RAM | 32 GB (31.3 GB usable) |
| OS | Microsoft Windows 11 Home Single Language (10.0.26300) |
| JDK | OpenJDK 25 (Temurin-25+36, 64-Bit Server VM, mixed mode, sharing) |
| Dataset | `data-big/` (`2026-09`, 20,000 rows/branch/day, seed `42`, chain revenue `16319000.54`) |
| Default JVM options | None (default G1 GC) |

## Measurement Method

- Command: `java -cp target/classes edu.itc.salesreport.engine.CpuBenchmark data-big`
- Fresh JVM process per benchmark run; the full benchmark set was executed twice under default JVM options (plus one optional run with `-XX:+UseParallelGC`).
- Per configuration (`pool-1`, `pool-2`, `pool-4`, `pool-8`, `pool-16`, `pool-32`, `pool-128`, `virtual`):
  - **1 warm-up run** (`run == 0`) followed by **5 measured runs** (`run == 1..5`).
  - Wall-clock time recorded with `System.nanoTime()` and converted to integer milliseconds; reported value is the **median** of the 5 measured runs (`Stats.median`).
  - Average process CPU utilisation recorded via `CpuMeter.start()` across the 5 measured runs (`CPU time / (wall time × 16 logical CPUs)`).
  - Every run — including the warm-up — is checked against `SequentialReportEngine` with `ReportCheck.requireSameTotals(expected, report)`. All runs passed with no `AssertionError`.
- Speed-up is calculated relative to `pool-1` within the same run (`oneThreadMs / medianMs`).

## Results — Run 1 (default JVM options)

| Engine | Median (ms) | Speed-up | CPU (%) |
| --- | ---: | ---: | ---: |
| `pool-1` | 1386 | 1.00x | 10.2 |
| `pool-2` | 778 | 1.78x | 17.4 |
| `pool-4` | 530 | 2.62x | 29.5 |
| `pool-8` | 397 | 3.49x | 51.3 |
| `pool-16` | 340 | 4.08x | 64.3 |
| `pool-32` | 321 | 4.32x | 62.1 |
| `pool-128` | 351 | 3.95x | 59.2 |
| `virtual` | 316 | 4.39x | 59.2 |

## Results — Run 2 (default JVM options)

| Engine | Median (ms) | Speed-up | CPU (%) |
| --- | ---: | ---: | ---: |
| `pool-1` | 1252 | 1.00x | 9.8 |
| `pool-2` | 771 | 1.62x | 17.5 |
| `pool-4` | 428 | 2.93x | 31.4 |
| `pool-8` | 336 | 3.73x | 50.9 |
| `pool-16` | 310 | 4.04x | 68.8 |
| `pool-32` | 299 | 4.19x | 66.0 |
| `pool-128` | 318 | 3.94x | 63.9 |
| `virtual` | 317 | 3.95x | 62.5 |

## Speed-up Chart (Run 1 vs. Ideal Capped at 8 Physical Cores)

```mermaid
xychart-beta
    title "CpuBenchmark Speed-up on data-big (Run 1, 8 physical / 16 logical CPUs)"
    x-axis ["pool-1", "pool-2", "pool-4", "pool-8", "pool-16", "pool-32", "pool-128", "virtual"]
    y-axis "Speed-up (x)" 0 --> 9
    bar [1.00, 1.78, 2.62, 3.49, 4.08, 4.32, 3.95, 4.39]
    line [1, 2, 4, 8, 8, 8, 8, 8]
```

*Bars show measured speed-up from Run 1; the line shows ideal linear speed-up capped at 8 physical cores.*

## Optional Experiment: `-XX:+UseParallelGC`

Command: `java -XX:+UseParallelGC -cp target/classes edu.itc.salesreport.engine.CpuBenchmark data-big`

| Engine | Median (ms) | Speed-up | CPU (%) |
| --- | ---: | ---: | ---: |
| `pool-1` | 1072 | 1.00x | 7.9 |
| `pool-2` | 707 | 1.52x | 13.6 |
| `pool-4` | 443 | 2.42x | 26.3 |
| `pool-8` | 292 | 3.67x | 46.3 |
| `pool-16` | 255 | 4.20x | 58.4 |
| `pool-32` | 269 | 3.99x | 61.2 |
| `pool-128` | 280 | 3.83x | 63.0 |
| `virtual` | 258 | 4.16x | 63.0 |

Switching from the default G1 GC to `-XX:+UseParallelGC` reduced median wall time across every configuration (e.g., `pool-1`: `1252–1386 ms` → `1072 ms`; `pool-16`: `310–340 ms` → `255 ms`) and cut `pool-1` CPU usage from `9.8–10.2%` to `7.9%` because Parallel GC spends less concurrent background CPU time maintaining G1 regions/barriers. However, the **speed-up ceiling stayed around `4.0–4.2x`**, confirming that garbage collection overhead affects absolute throughput while memory bandwidth and sequential work still cap parallel scaling.

## Analysis

**(a) From which pool size does the speed-up stop growing?**

Speed-up climbs sharply through `pool-8` (`3.49x` / `3.73x`) and reaches a plateau at **`pool-16`** (`4.08x` / `4.04x`, `340 ms` / `310 ms`). Going to `pool-32` only nudges median time by `11–19 ms` (`3.5–5.6%`, well within run-to-run noise: `pool-1` alone varied by `10.7%` between Run 1 and Run 2, and `virtual` varied by `11%` in speed-up from `4.39x` to `3.95x`). At `pool-128` (`8 × cores`), speed-up actually **drops** (`3.95x` / `3.94x`, `351 ms` / `318 ms`) due to extra thread-scheduling overhead.

**(b) Why is it far below the ideal (8x), even though the CPU is ~59–69% busy?**

1. **Garbage collection overhead:** Even `pool-1` consumes `10.2%` (Run 1) and `9.8%` (Run 2) of 16 logical CPUs — about **`1.57–1.63` logical CPUs** for a single application thread — because the GC runs concurrently in background threads to reclaim millions of short-lived `String` and `BigDecimal` objects parsed from `data-big/`. With `-XX:+UseParallelGC`, `pool-1` drops to `1072 ms` (`7.9%` CPU, ~`1.26` CPUs) and `pool-16` drops to `255 ms`, confirming GC work takes a real slice of the budget.
2. **Shared memory bandwidth and cache contention:** Parsing CSV rows, allocating `SaleTransaction`/`BigDecimal` objects, and updating per-file `HashMap`s are memory-bandwidth-intensive. All 8 physical cores share the same RAM channels and L3 cache, so adding more active threads quickly saturates memory rather than arithmetic units.
3. **Amdahl's law (non-parallel parts):** Listing files per branch, submitting futures, merging the 90 `BranchTotals` maps, and calling `ReportAssembler.assemble(...)` run sequentially on the main thread. If even ~12–15% of the runtime is serial (or effectively serialised by GC pauses and OS file-cache calls), Amdahl's law caps the achievable speed-up well below 8x.

**(c) Do virtual threads help here? Why or why not?**

No — virtual threads do **not** beat a well-sized platform thread pool for this CPU-bound workload. In Run 1 `virtual` ran in `316 ms` (`4.39x`, `59.2%` CPU), and in Run 2 it ran in `317 ms` (`3.95x`, `62.5%` CPU), virtually tied with `pool-16` (`340 ms` / `310 ms`) and `pool-32` (`321 ms` / `299 ms`). Virtual threads shine when tasks spend most of their time **blocked on I/O** so thousands of them can share a few carrier threads. Here, the 90 tasks read from the OS page cache and compute continuously without blocking, so they are still limited by the same 16 logical CPUs, shared memory bandwidth, and GC.

## Decision

For computing work on our machine we choose a pool of **16** threads (equal to the 16 logical CPUs), because it consistently reaches the performance plateau across all runs (`340 ms` / `4.08x` in Run 1, `310 ms` / `4.04x` in Run 2, and `255 ms` / `4.20x` with `-XX:+UseParallelGC`), outperforms `pool-8` in every run (`397 ms`, `336 ms`, `292 ms`), and avoids the unnecessary thread overhead and slight regression seen at `pool-128` (`351 ms`, `318 ms`, `280 ms`).
