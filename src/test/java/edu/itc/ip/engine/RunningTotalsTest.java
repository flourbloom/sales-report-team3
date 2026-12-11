package edu.itc.ip.engine;

import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.itc.ip.RunningTotals;
import edu.itc.ip.model.SaleTransaction;
import java.util.List;
import org.junit.jupiter.api.Test;

class RunningTotalsTest {
    @Test
    void atomicTotalsAreAlwaysRight() throws Exception {
        checkFiftyRuns("atomic");
    }

    private void checkFiftyRuns(String impl) throws Exception {
        List<List<SaleTransaction>> files =
                LostUpdateExperiment.loadFiles(50);
        RunningTotals expected = LostUpdateExperiment.baseline(files);

        for (int run = 1; run <= 50; run++) {
            RunningTotals totals = LostUpdateExperiment.create(impl);
            assertTrue(LostUpdateExperiment.runOnce(totals, files, 8),
                    "workers should finish on run " + run);
            assertTrue(LostUpdateExperiment.sameTotals(expected, totals),
                    "totals should match on run " + run);
        }
    }
}
