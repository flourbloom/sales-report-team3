package edu.itc.ip.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.itc.ip.ingest.SalesDataGenerator;
import edu.itc.ip.model.MonthlyReport;
import java.nio.file.Path;
import java.time.YearMonth;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SharedTotalsReportEngineTest {
    private static final YearMonth MONTH = YearMonth.of(2026, 9);

    @Test
    void sharedEngineMatchesSequentialAcrossFiftyRunsAndLimitsOpenFiles(
            @TempDir Path dataDir) {
        new SalesDataGenerator().generate(MONTH, 50, 42L, dataDir);
        MonthlyReport expected = new SequentialReportEngine().generate(MONTH, dataDir);

        for (int run = 0; run < 50; run++) {
            SharedTotalsReportEngine engine = new SharedTotalsReportEngine();
            MonthlyReport actual = engine.generate(MONTH, dataDir);
            assertEquals(expected, actual, "report differs on run " + run);
            assertTrue(engine.peakOpenFiles() <= 4,
                    "more than four files were read concurrently on run " + run);
        }
    }

    @Test
    void poolEngineFromLab04StillMatches(@TempDir Path dataDir) {
        new SalesDataGenerator().generate(MONTH, 50, 42L, dataDir);
        MonthlyReport expected = new SequentialReportEngine().generate(MONTH, dataDir);
        MonthlyReport actual = new PoolReportEngine(8).generate(MONTH, dataDir);
        assertEquals(expected, actual);
    }
}
