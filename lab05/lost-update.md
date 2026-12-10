CPU: AMD Ryzen 9 8945HS w/ Radeon 780M Graphics, 8 cores (16 logical processors)

## Experiment Runs (`UnsafeRunningTotals`, 20 runs each)

| Threads | Rows per file | Wrong runs (of 20) | Lowest rows seen | Expected rows |
|---------|---------------|--------------------|------------------|---------------|
| 1       | 50            | 0                  | 4500             | 4500          |
| 2       | 50            | 20                 | 3437             | 4500          |
| 8       | 50            | 20                 | 2518             | 4500          |
| 8       | 500           | 20                 | 15005            | 44987         |

## How `rows++` Loses an Update (`41` → `42` instead of `43`)

| T1 | T2 |
|---|---|
| `read rows` → `41` | |
| | `read rows` → `41` |
| `add 1` → `42` | |
| `write rows = 42` | `add 1` → `42` |
| | `write rows = 42` *(overwrites T1's update)* |

## Explanation

With one thread, every read-modify-write and check-then-act sequence finishes before the next transaction begins, so no two operations ever overlap on `rows`, `revenue`, or `byCategory`. With more threads running concurrently without synchronization, more threads interleave between reading and writing the same shared fields, causing more updates to be overwritten and lost.
