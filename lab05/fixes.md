# Task 2: Synchronized Totals

## Experiment 1: The Wrong Lock (`synchronized (new Object())`)
- **Result:** `sync, 8 threads, 20 runs: 20 wrong, 0 hangs, lowest rows 1156 of 4500`
- **Reason:** Calling `new Object()` creates a brand-new monitor object on every `add()` call, so threads never contend on the same lock and still execute the read-modify-write updates concurrently.

## Experiment 2: `volatile`
- **Result:** `volatile, 8 threads, 20 runs: 20 wrong, 0 hangs, lowest rows 1781 of 4500`
- **Reason:** `volatile` guarantees memory visibility of individual reads and writes across threads, but does not make compound read-modify-write operations (`rows++` and `revenue = revenue.add(r)`) atomic.

## Why `t.revenue()` is computed before the `synchronized` block
`t.revenue()` only reads immutable fields of `SaleTransaction` and does not touch any shared state, so computing it outside the `synchronized` block keeps the critical section as short as possible and reduces lock contention.