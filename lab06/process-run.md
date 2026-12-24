# Lab-06 Task 4: One Worker Process per Branch

## 1. Single Worker Tests (`WorkerMain`)

```text
> java -cp target/classes edu.itc.salesreport.ipc.WorkerMain PNH 2026-09 data
[worker 19780] PNH started
SUMMARY|branch=PNH|revenue=1355958.75|discounts=5566.50|receipts=50046|cat.Beverages=73179.14|cat.Electronics=468835.85|cat.Grocery=315918.19|cat.Household=190749.54|cat.Personal Care=262324.60|cat.Stationery=44951.43
[worker 19780] PNH done, 149969 rows
> echo $LASTEXITCODE
0

> java -cp target/classes edu.itc.salesreport.ipc.WorkerMain PNH
usage: WorkerMain BRANCH yyyy-MM dataDir
> echo $LASTEXITCODE
2

> java -cp target/classes edu.itc.salesreport.ipc.WorkerMain XYZ 2026-09 data
[worker 34440] XYZ started
[worker 34440] no files for XYZ
> echo $LASTEXITCODE
3
```

## 2. Parent Run (`ProcessReportEngine`)

```text
> java -cp target/classes edu.itc.salesreport.ipc.ProcessReportEngine data
parent pid 8348
[worker 13548] PNH started
[worker 15208] BTB started
[worker 15188] REP started
[worker 13548] PNH done, 149969 rows
[worker 15188] REP done, 149970 rows
[worker 15208] BTB done, 149966 rows
PNH pid 13548 exit 0 revenue 1355958.75
REP pid 15188 exit 0 revenue 1357597.86
BTB pid 15208 exit 0 revenue 1359435.98
3 workers finished in 433 ms
```

All three branch revenues match the `SequentialReportEngine` baseline (`1355958.75`, `1357597.86`, `1359435.98`).

## 3. Fault Drills

### Crash Drill (`WORKER_FAIL=PNH`)
```text
> $env:WORKER_FAIL="PNH"
> java -cp target/classes edu.itc.salesreport.ipc.ProcessReportEngine data
parent pid 14388
[worker 24740] PNH started
Exception in thread "main" java.lang.IllegalStateException: simulated crash in PNH
	at edu.itc.salesreport.ipc.WorkerMain.failIfAsked(WorkerMain.java:57)
	at edu.itc.salesreport.ipc.WorkerMain.main(WorkerMain.java:32)
[worker 34572] REP started
[worker 14080] BTB started
[worker 14080] BTB done, 149966 rows
[worker 34572] REP done, 149970 rows
PNH pid 24740 FAILED: exit code 1
REP pid 34572 exit 0 revenue 1357597.86
BTB pid 14080 exit 0 revenue 1359435.98
3 workers finished in 392 ms
```

### Hang Drill (`WORKER_HANG=REP`)
```text
> $env:WORKER_HANG="REP"
> java -cp target/classes edu.itc.salesreport.ipc.ProcessReportEngine data
parent pid 25532
[worker 4356] PNH started
[worker 22956] REP started
[worker 13340] BTB started
[worker 13340] BTB done, 149966 rows
[worker 4356] PNH done, 149969 rows
PNH pid 4356 exit 0 revenue 1355958.75
REP pid 22956 FAILED: timeout after 10 s
BTB pid 13340 exit 0 revenue 1359435.98
3 workers finished in 10425 ms
```

After the hang drill, `jcmd -l` confirmed no `WorkerMain` process was left running (only VS Code's Java language server PID `6292` and `JCmd` PID `34316` appeared).

## 4. Exit Codes

| Exit Code | Meaning |
|---|---|
| `0` | Success: branch processed and one `SUMMARY` line printed on stdout |
| `1` | Uncaught exception / crash (e.g., `WORKER_FAIL=PNH`) |
| `2` | Wrong arguments (usage error) |
| `3` | No data files found for the given branch/month |

## 5. Process Isolation

When `PNH` crashed with `exit code 1`, `REP` and `BTB` were unaffected because each branch ran in its own separate JVM process, and both finished normally with `exit 0` and the correct revenues. If the three branches had been threads inside a single JVM and one thread had called `System.exit(1)`, the entire JVM would have terminated immediately, killing `REP` and `BTB` before they could finish.