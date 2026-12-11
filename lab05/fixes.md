# Lab 05: Atomic running totals

## Why `getOrDefault` + `put` still loses updates

In the first atomic implementation, the row count and total revenue were
correct, but category revenue was not. For example, one 8-thread run produced:

```text
byCategory={Electronics=14453.23, Grocery=8824.37, Household=5334.67, Beverages=4249.27, Personal Care=9761.07, Stationery=3507.34}
expected  ={Grocery=9010.30, Electronics=14656.23, Stationery=3588.42, Personal Care=10020.18, Beverages=4318.67, Household=5449.62}
```

`ConcurrentHashMap` makes individual operations safe, but the pair
`getOrDefault` then `put` is not one atomic operation. Two threads can read the
same old category total, add their own transaction, and write competing
results; one update overwrites the other. `merge` performs the per-key
read-and-add-and-write atomically, so all category totals are retained.

## Timing

CPU: 13th Gen Intel(R) Core(TM) i5-13420H, 8 cores / 12 logical processors.
Java reported 12 available processors. `TotalsTiming 2000` processed 179,977
rows. Times are milliseconds; each median is from five measured runs after one
warm-up.

| Implementation | Threads | Median ms | Measured runs (ms) |
|---|---:|---:|---|
| sync | 1 | 14 | 13, 13, 14, 17, 19 |
| sync | 2 | 34 | 28, 30, 34, 40, 44 |
| sync | 4 | 42 | 34, 36, 42, 42, 47 |
| sync | 8 | 34 | 28, 29, 34, 44, 46 |
| atomic | 1 | 14 | 13, 14, 14, 14, 18 |
| atomic | 2 | 24 | 18, 22, 24, 24, 26 |
| atomic | 4 | 31 | 27, 30, 31, 31, 34 |
| atomic | 8 | 38 | 37, 37, 38, 39, 40 |

On this run, more threads did not make these totals faster: one thread was
fastest for both implementations. Every transaction updates the same shared
totals and a small set of categories, creating **contention**. The synchronized
implementation waits for the lock, while atomic updates may contend on shared
values and retry compare-and-swap operations. More worker threads add that
overhead without enough independent work to offset it.
