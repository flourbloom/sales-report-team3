# Lab-06 Task 2: Waiting Work Benchmark (`IoBenchmark`)

## 1. Measurement Method

The benchmark compares five configurations on `data` (`2026-09`, 90 files, 5,000 rows/branch/day, 900 pages of 500 rows):

- `pool-4`
- `pool-16`
- `pool-64`
- `pool-256`
- `virtual`

Command (each configuration runs in a separate fresh JVM, executed twice):

```powershell
foreach ($m in 'pool-4','pool-16','pool-64','pool-256','virtual') {
    java -cp target/classes edu.itc.salesreport.engine.IoBenchmark $m data
}
```

For each configuration:

- Run **1 warm-up** (`run == 0`) followed by **5 measured runs** (`run == 1..5`).
- Simulate a **20 ms** blocking storage wait (`Thread.sleep(20)`) per 500-row page via `SlowStorage` (file contents cached in memory so only waiting + parsing are timed).
- Record median wall-clock execution time (`Stats.median`), throughput (`pages/s`), per-page submission-to-completion latency (`p50` and `p95`), and average JVM CPU utilisation (`CpuMeter`).
- Verify every run's merged chain revenue against `SequentialReportEngine` (`4072992.59`).

## 2. Hardware and Environment

- **CPU:** 13th Gen Intel(R) Core(TM) i5-13420H
- **Physical cores:** 8 (4 Performance + 4 Efficient)
- **Logical CPUs:** 12
- **RAM:** 16 GB (15.6 GB usable)
- **OS:** Windows 11 (64-bit, build `10.0.26300`)
- **JDK:** Oracle JDK 25.0.4 (`25.0.4+7-LTS-189`, 64-Bit HotSpot Server VM)
- **Maven:** Apache Maven 3.9.12

## 3. Results - Run 1

| Configuration | Median (ms) | Pages/s | p50 (ms) | p95 (ms) | CPU (%) |
| ------------- | ----------: | ------: | -------: | -------: | ------: |
| `pool-4`      |        4877 |     185 |     2457 |     4644 |     1.4 |
| `pool-16`     |        1233 |     730 |      619 |     1172 |     5.6 |
| `pool-64`     |         331 |    2719 |      169 |      312 |    18.3 |
| `pool-256`    |         134 |    6716 |       81 |      171 |    49.0 |
| `virtual`     |         120 |    7500 |       75 |      118 |    55.1 |

## 4. Results - Run 2

| Configuration | Median (ms) | Pages/s | p50 (ms) | p95 (ms) | CPU (%) |
| ------------- | ----------: | ------: | -------: | -------: | ------: |
| `pool-4`      |        4911 |     183 |     2450 |     4647 |     1.4 |
| `pool-16`     |        1233 |     730 |      620 |     1173 |     5.5 |
| `pool-64`     |         336 |    2679 |      169 |      316 |    25.7 |
| `pool-256`    |         124 |    7258 |       71 |      143 |    73.0 |
| `virtual`     |         114 |    7895 |       63 |      108 |    63.5 |

## 5. Throughput Chart (Run 1)

```mermaid
xychart-beta
    title "Waiting Work: Throughput (Run 1)"
    x-axis ["pool-4", "pool-16", "pool-64", "pool-256", "virtual"]
    y-axis "Pages per second" 0 --> 8500
    bar [185, 730, 2719, 6716, 7500]
```

## 6. Analysis

- **Queueing latency dominates small pools:** With 900 pages each blocking for `20 ms`, `pool-4` can only wait on 4 pages at a time (`225` waves × `~21.7 ms` ≈ `4,877–4,911 ms`, `p95 = 4,644–4,647 ms`, `1.4%` CPU). Even `pool-16` (larger than the 12 logical CPUs) takes `1,233 ms` (`730 pages/s`, `p95 = 1,172–1,173 ms`) because tasks spend most of their lifetime queued waiting for an OS thread rather than using a CPU (`5.5–5.6%` CPU).
- **Virtual threads eliminate thread-pool queueing without heavy OS threads:** `Executors.newVirtualThreadPerTaskExecutor()` starts all 900 page tasks concurrently; whenever `SlowStorage.readPage` calls `Thread.sleep(20)`, the virtual thread unmounts from its ForkJoin carrier thread so the 12 carrier threads only run actual CSV parsing. This delivers the highest throughput (**`7,500–7,895 pages/s`**, median **`114–120 ms`**) and tightest tail latency (**`p95 = 108–118 ms`** vs `143–171 ms` for `pool-256`) without allocating 256 native OS thread stacks.
