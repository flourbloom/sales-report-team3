# Task 5: Guarded-by Documentation

| Class / State | Field | Guard | Why |
|---|---|---|---|
| `SynchronizedRunningTotals` | `rows`, `revenue`, `byCategory` | lock of `this` | All three fields update together in `add()` and are read together via `synchronized` getters. |
| `AtomicRunningTotals` | `rows` | `LongAdder` (atomic) | Contention-friendly counter incremented on every transaction. |
| `AtomicRunningTotals` | `revenue` | `AtomicReference<BigDecimal>` (CAS) | Lock-free atomic accumulation via `accumulateAndGet`. |
| `AtomicRunningTotals` | `byCategory` | `ConcurrentHashMap` + `merge` | Single-operation atomic per-key updates without explicit locking. |
| `SharedBranchTotals` | `totals` (`BranchAccumulator`) | lock of `this` | `BranchAccumulator` is not thread-safe; both `add()` and `snapshot()` hold `this`. |
| `SharedTotalsReportEngine` | `branches` | `ConcurrentHashMap` | Atomic `computeIfAbsent` ensures one `SharedBranchTotals` instance per branch. |
| `SharedTotalsReportEngine` | `invalidRowsByFile` | `ConcurrentHashMap` | Each file task writes its own key concurrently without blocking other files. |
| `SharedTotalsReportEngine` | `openFiles`, `peakOpenFiles` | `AtomicInteger` | Lock-free tracking of concurrent file reads and peak watermark under `Semaphore(4)`. |
| `BoundedBuffer` | `items` (`ArrayDeque`) | lock of `this` | Producer `put()` and consumer `take()` mutate the shared deque under `synchronized` + `wait`/`notifyAll`. |
| `ConditionBuffer` | `items` (`ArrayDeque`) | `ReentrantLock` (`lock`) | Guarded by `lock` with separate `notFull` and `notEmpty` `Condition` queues. |
| `BranchLedger` | `revenue` | lock of `this` | Read via `synchronized revenue()`, updated via `adjustRevenue()` while holding `this` (checked by `Thread.holdsLock(this)`). |
| `RevenueCorrections.transfer` | two `BranchLedger`s | both ledger monitors in ascending `branchCode` order | Global alphabetical lock order prevents circular wait between concurrent opposing transfers. |

## Lock-order rule

Whenever an operation needs more than one `BranchLedger`, acquire the ledger with the lexicographically smaller branch code first. Acquire the other ledger second. Do not add a correction path that locks the ledgers in caller-supplied order.
