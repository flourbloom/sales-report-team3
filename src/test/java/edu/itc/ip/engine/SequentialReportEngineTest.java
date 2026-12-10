package edu.itc.ip.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;

import edu.itc.ip.ingest.SalesDataGenerator;
import edu.itc.ip.model.MonthlyReport;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.YearMonth;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SequentialReportEngineTest {
    private static final YearMonth MONTH = YearMonth.of(2026, 9);

    @Test
    void sequentialMatchesKnownOracleAndPoolEngine(@TempDir Path dataDir) {
        new SalesDataGenerator().generate(MONTH, 50, 42L, dataDir);

        MonthlyReport sequential = new SequentialReportEngine().generate(MONTH, dataDir);
        MonthlyReport pooled = new PoolReportEngine(4).generate(MONTH, dataDir);

        assertEquals(3, sequential.branches().size());
        assertEquals(new BigDecimal("47043.42"), sequential.chain().revenue());
        assertEquals(sequential, pooled);
    }
}
