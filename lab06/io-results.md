
# Lab-06 Task 2: Waiting Work Benchmark

## 1. Measurement Method

The benchmark compares five configurations:

- pool-4
- pool-16
- pool-64
- pool-256
- virtual

Each configuration runs in a separate JVM.

For each configuration:

- Run 1 warm-up.
- Run 5 measured runs.
- Calculate the median execution time.
- Measure page latency from the submission time.
- Check that the final revenue matches the SequentialReportEngine.
- Calculate throughput in pages per second.

The benchmark uses SlowStorage, which simulates a 20 ms waiting time
for every page of 500 rows.

Total pages: 900.

## 2. Hardware and Environment

- CPU: [Write your CPU model]
- Physical cores: [Write number]
- Logical CPUs: [Write number]
- RAM: [Write RAM]
- OS: [Write operating system]
- JDK: [Write Java version]
- Maven: [Write Maven version]

## 3. Results - Run 1

| Configuration | Median (ms) |  Pages/s | p50 (ms) | p95 (ms) |  CPU (%) |
| ------------- | ----------: | -------: | -------: | -------: | -------: |
| pool-4        |    [result] | [result] | [result] | [result] | [result] |
| pool-16       |    [result] | [result] | [result] | [result] | [result] |
| pool-64       |    [result] | [result] | [result] | [result] | [result] |
| pool-256      |    [result] | [result] | [result] | [result] | [result] |
| virtual       |    [result] | [result] | [result] | [result] | [result] |

## 4. Results - Run 2

| Configuration | Median (ms) |  Pages/s | p50 (ms) | p95 (ms) |  CPU (%) |
| ------------- | ----------: | -------: | -------: | -------: | -------: |
| pool-4        |    [result] | [result] | [result] | [result] | [result] |
| pool-16       |    [result] | [result] | [result] | [result] | [result] |
| pool-64       |    [result] | [result] | [result] | [result] | [result] |
| pool-256      |    [result] | [result] | [result] | [result] | [result] |
| virtual       |    [result] | [result] | [result] | [result] | [result] |

## 5. Throughput Chart

Use the Run 1 throughput values below after replacing them
with your measured results.

```mermaid
xychart-beta
    title "Waiting Work: Throughput"
    x-axis ["pool-4", "pool-16", "pool-64", "pool-256", "virtual"]
    y-axis "Pages per second" 0 --> 13000
    bar [0, 0, 0, 0, 0]
```
