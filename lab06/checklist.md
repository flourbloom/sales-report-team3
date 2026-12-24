# Lab-06 Checklist

### Task 0 (Setup)

- [X] **T0** · Seavhong CHEA · `.gitignore`, `src/main/java/edu/itc/salesreport/{model,ingest,engine}/*`, `src/test/java/edu/itc/salesreport/engine/EnginesMatchSequentialTest.java` _(no blocker)_

### Task 1–4

- [X] **T1** · Kiv Sovannlyda · `ObserveRun.java`, `lab06/thread-dump.txt`, `lab06/observations.md` _(needs T0)_
- [ ] **T2** · Pav Ratana · `IoBenchmark.java`, `lab06/io-results.md` _(needs T0)_
- [X] **T3** · Seavhong CHEA · `CpuBenchmark.java`, `lab06/cpu-results.md` _(needs T0)_
- [X] **T4** · Kiv Sovannlyda · `SummaryLine.java`, `WorkerMain.java`, `ProcessReportEngine.java`, `ProcessReportEngineTest.java`, `lab06/process-run.md` _(needs T0)_

### Task 5

- [ ] **T5.1** · Pav Ratana · `ModelComparison.java`, `lab06/comparison.md` _(needs T4)_
- [ ] **T5.2** · PiVathanak · `lab06/adr-006-multitasking-model.md`, `lab06/README.md` _(needs T1, T2, T3, T4, T5.1)_

### Challenge

- [X] **CH** · PiVathanak · `FlowIngestion.java`, `FlowIngestionTest.java`, `lab06/backpressure.md` _(needs T0)_

```mermaid
flowchart LR
    classDef seavhong fill:#dbeafe,stroke:#2563eb,color:#1e3a8a
    classDef kiv fill:#dcfce7,stroke:#16a34a,color:#14532d
    classDef pav fill:#fef3c7,stroke:#d97706,color:#78350f
    classDef pivathanak fill:#f3e8ff,stroke:#9333ea,color:#581c87

    T0["T0 · Seavhong CHEA<br/>Setup & Kit A/B"]:::seavhong
    T1["T1 · Kiv Sovannlyda<br/>Processes & Threads"]:::kiv
    T2["T2 · Pav Ratana<br/>I/O Benchmark"]:::pav
    T3["T3 · Seavhong CHEA<br/>CPU Benchmark"]:::seavhong
    T4["T4 · Kiv Sovannlyda<br/>Worker Processes"]:::kiv
    T51["T5.1 · Pav Ratana<br/>Model Comparison"]:::pav
    T52["T5.2 · PiVathanak<br/>ADR-006 & README"]:::pivathanak
    CH["CH · PiVathanak<br/>Flow Back-pressure"]:::pivathanak

    T0 --> T1
    T0 --> T2
    T0 --> T3
    T0 --> T4
    T0 --> CH
    T4 --> T51
    T1 --> T52
    T2 --> T52
    T3 --> T52
    T4 --> T52
    T51 --> T52
```
