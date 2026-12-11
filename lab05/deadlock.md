# Task 5: Deadlock and Lock Ordering

## Reproducing the deadlock

`DeadlockDemo --deadlock` starts two correction threads:

- `deadlock-PNH-then-REP` acquires the PNH ledger monitor, then requests REP.
- `deadlock-REP-then-PNH` acquires the REP ledger monitor, then requests PNH.

A latch makes each thread hold its first monitor before it attempts the second. This reliably creates a circular wait.

Run from the project root in PowerShell:

```powershell
java -cp target/classes edu.itc.ip.engine.DeadlockDemo --deadlock
```

The program prints its process ID and remains alive. In a second PowerShell window, replace `<PID>` with that number:

```powershell
jcmd <PID> Thread.print > lab05/deadlock-dump.txt
```

After saving the dump, stop the demonstration with Ctrl+C in the first window.

## Thread-dump analysis

Complete this section using the actual `deadlock-dump.txt` captured on your machine.

| Thread | Lock currently held | Lock being waited for | Source operation |
|---|---|---|---|
| `deadlock-PNH-then-REP` | PNH ledger monitor | REP ledger monitor | `unsafeTransferForDemo`, nested `synchronized (destination)` |
| `deadlock-REP-then-PNH` | REP ledger monitor | PNH ledger monitor | `unsafeTransferForDemo`, nested `synchronized (destination)` |

The two threads form a circular wait: each owns the monitor the other needs. Neither can proceed, so neither can release its first monitor.

## Fix: one global lock order

`RevenueCorrections.transfer` compares the branch codes and always acquires the ledger monitors in ascending alphabetical order. For PNH and REP, PNH is always acquired before REP, regardless of transfer direction.

Because every correction follows the same order, two threads cannot each hold one of the required locks while waiting for the other in the opposite order. The test performs opposing transfers concurrently and checks that they complete within a timeout and preserve the combined revenue.

## Corrected demonstration

```powershell
java -cp target/classes edu.itc.ip.engine.DeadlockDemo
```

Expected combined revenue: `2000.00`.
