# Lab-06 Task 1: Processes and Threads

## Hardware & Environment
- **CPU:** Intel Core Ultra 9 275HX
- **Cores / Logical CPUs:** 24 cores / 24 logical CPUs
- **RAM:** 64 GB
- **OS:** Windows 11 (amd64)
- **JDK:** Oracle JDK 25.0.1 (`25.0.1+8-LTS-27`)
- **Maven:** Apache Maven 3.10.0

## Measurements (`data-big`)

| Metric | `pool` mode (60 s) | `virtual` mode (20 s) |
|---|---|---|
| PID (from `ObserveRun`) | `18620` (first run: `26040`) | `8928` |
| Parent PID | `17620` | `4768` |
| Java threads after run / peak | `7` / `31` | `32` / `32` (24 carriers stay alive) |
| `jcmd Thread.print` entries | `59` total: `24` `pool-…-thread-…`, `18` `GC Thread#…`, `2` `CompilerThread`, `1` `main`, `14` other JVM helpers | Virtual threads are not listed in `Thread.print` |
| OS threads (Task Manager) | `64` | `65` |
| Memory (Task Manager) | `12,855,948 K` (~12.3 GB) | `12,654,916 K` (~12.1 GB) |
| CPU % (Task Manager) | `57%` | `52%` |
| CPU time used | `830,734 ms` (first run) / `836,109 ms` (second run) | `285,968 ms` |

## Answers

**(a) Why does the OS show more threads than "java threads"?**
`ThreadMXBean.getThreadCount()` ("java threads") only counts live Java-level threads managed by the JVM. The OS (Task Manager) sees every native thread belonging to the process—including the JVM's internal C/C++ threads such as the 18 garbage collector threads (`GC Thread#…`), the 2 JIT compiler threads (`C1/C2 CompilerThread`), the VM thread, and other helper threads that are not exposed as Java threads.

**(b) Which threads are yours?**
Only the `main` thread (1) and the `pool-…-thread-…` worker threads (24, matching the 24 logical CPUs) created by `PoolReportEngine`. All other threads (`GC Thread#…`, `C1/C2 CompilerThread`, `Reference Handler`, `Finalizer`, `Signal Dispatcher`, `Attach Listener`, etc.) are created and managed by the JVM itself.

**(c) Why is "CPU time used" much larger than the wall time of the run?**
Total CPU time sums the time spent executing across all CPU cores simultaneously. In the 60-second `pool` run, our 24 worker threads plus the 18 GC threads ran in parallel across 24 logical CPUs, burning about 831–836 seconds of combined CPU time in 60 seconds of real-world wall time (roughly 13.8–13.9× wall time). Similarly, the 20-second `virtual` run used 286 seconds of combined CPU time (~14.3× wall time).