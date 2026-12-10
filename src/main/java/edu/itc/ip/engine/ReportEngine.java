package edu.itc.ip.engine;

import java.nio.file.Path;
import java.time.YearMonth;

import edu.itc.ip.model.MonthlyReport;

public interface ReportEngine {
    MonthlyReport generate(YearMonth month, Path dataDir);
}