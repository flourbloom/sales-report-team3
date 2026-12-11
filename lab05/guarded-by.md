# Task 5: Guarded-by Documentation

| State / operation | Guard | Access rule |
|---|---|---|
| `BranchLedger.revenue` | `this` (the ledger object's monitor) | Read through synchronized `revenue()`; updates only while holding this monitor. |
| `BranchLedger.branchCode` | final field; no mutable-state lock required | Set once in the constructor and safely published as a final field. |
| `BranchLedger.adjustRevenue` | `this` | Package-private method checks `Thread.holdsLock(this)` before modifying the balance. |
| Two-ledger transfer | Both ledger monitors | Acquire both monitors in ascending alphabetical `branchCode` order, then debit and credit while both are held. |
| `RevenueCorrections.transfer` | Source and destination ledger monitors | The method owns the global lock-order rule; callers must not acquire these locks in another order. |

## Lock-order rule

Whenever an operation needs more than one `BranchLedger`, acquire the ledger with the lexicographically smaller branch code first. Acquire the other ledger second. Do not add a correction path that locks the ledgers in caller-supplied order.
