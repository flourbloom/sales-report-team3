
# Lab-06 Task 5.1: Model Comparison

## 1. Measurement Method

This task compares four multitasking models:

1. Sequential processing
2. Platform thread pool
3. Virtual threads
4. Separate worker JVM processes

All models process the same data-big dataset for September 2026.

The SequentialReportEngine is used as the baseline.

For each model:

- Run 1 warm-up.
- Run 5 measured runs.
- Calculate the median execution time.
- Measure CPU utilisation.
- Record peak platform thread count.
- Check that the results match the sequential baseline.

The comparison uses the same computer and dataset for all four models.

## 2. Hardware and Environment

- CPU: [Write your CPU model]
- Physical cores: [Write number]
- Logical CPUs: [Write number]
- RAM: [Write RAM]
- OS: [Write operating system]
- JDK: [Write Java version]
- Maven: [Write Maven version]

## 3. Results - Run 1

Copy the output from the first execution of ModelComparison.

| Model         | Median (ms) | Speed-up |  CPU (%) | Peak threads |
| ------------- | ----------: | -------: | -------: | -----------: |
| Sequential    |    [result] |    1.00x | [result] |     [result] |
| Platform pool |    [result] | [result] | [result] |     [result] |
| Virtual       |    [result] | [result] | [result] |     [result] |
| Process       |    [result] | [result] | [result] |     [result] |

## 4. Results - Run 2

Copy the output from the second execution of ModelComparison.

| Model         | Median (ms) | Speed-up |  CPU (%) | Peak threads |
| ------------- | ----------: | -------: | -------: | -----------: |
| Sequential    |    [result] |    1.00x | [result] |     [result] |
| Platform pool |    [result] | [result] | [result] |     [result] |
| Virtual       |    [result] | [result] | [result] |     [result] |
| Process       |    [result] | [result] | [result] |     [result] |

## 5. Crash in One Branch

| Model            | What happens if one branch crashes?                                                                                                                                                              |
| ---------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ |
| Sequential       | A failure while processing a branch stops the report run. The other branches are not processed after the failure.                                                                                |
| Platform pool    | A failed task causes report generation to fail when its Future result is collected. The JVM can continue running, but the report is incomplete. Calling System.exit() terminates the entire JVM. |
| Virtual threads  | A failed task causes report generation to fail when its Future result is collected. Calling System.exit() terminates the entire JVM.                                                             |
| Worker processes | Each branch has its own JVM. If PNH crashes, REP and BTB can still finish successfully.                                                                                                          |

The Task 4 crash drill demonstrated process isolation.

When PNH crashed with exit code 1, REP and BTB still completed
with exit code 0.

The branch revenues were:

- PNH: 1355958.75
- REP: 1357597.86
- BTB: 1359435.98

## 6. Explanation of Results

### A. Why does the process model show almost 0% CPU?

CpuMeter measures the CPU time of the parent JVM only.

In the process model, the actual report calculation happens
inside three separate child JVM processes.

Their CPU usage is not included in the parent's CPU measurement.

Therefore, the process model can show very low CPU utilisation
even though the worker processes are doing real computation.

### B. Why is the process model slower than the platform pool?

Each worker JVM processes one branch using its own normal
execution flow.

The platform pool can process multiple day files concurrently
inside one JVM using several worker threads.

The process model also has additional overhead:

- Starting three JVM processes.
- Initialising each JVM.
- Loading classes separately.
- Communicating summaries between processes.

These costs make the process model slower than the platform
pool in our benchmark.

## 7. Discussion

The platform pool is suitable for CPU-heavy work because it
can use multiple platform threads to process files concurrently.

Virtual threads are useful for I/O-heavy work where tasks spend
most of their time waiting.

Separate worker processes provide stronger isolation. A crash
inside one worker does not automatically terminate the other
workers.

The best model depends on the type of work and the measured
performance.

## 8. Conclusion

The benchmark compares the execution time, speed-up, CPU
utilisation, and peak thread count of four multitasking models.

Every model must produce the same totals as the sequential
baseline.

The platform pool is expected to perform well for CPU-heavy
processing, while virtual threads are useful for waiting work.

Worker processes are slower in this experiment, but provide
better isolation between branches.
