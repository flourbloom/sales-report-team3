package edu.itc.ip.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;

class RevenueCorrectionsTest {

    @Test
    void opposingCorrectionsCompleteWithoutDeadlockAndPreserveTotal() {
        assertTimeoutPreemptively(Duration.ofSeconds(10), () -> {
            BranchLedger pnh =
                    new BranchLedger("PNH", new BigDecimal("1000.00"));
            BranchLedger rep =
                    new BranchLedger("REP", new BigDecimal("1000.00"));

            ExecutorService executor = Executors.newFixedThreadPool(2);
            try {
                Future<?> forward = executor.submit(() -> {
                    for (int i = 0; i < 1000; i++) {
                        RevenueCorrections.transfer(
                                pnh, rep, new BigDecimal("1.00"));
                    }
                });

                Future<?> backward = executor.submit(() -> {
                    for (int i = 0; i < 1000; i++) {
                        RevenueCorrections.transfer(
                                rep, pnh, new BigDecimal("1.00"));
                    }
                });

                forward.get(8, TimeUnit.SECONDS);
                backward.get(8, TimeUnit.SECONDS);

                assertEquals(
                        0,
                        pnh.revenue().add(rep.revenue())
                                .compareTo(new BigDecimal("2000.00")),
                        "Transfers must preserve the combined revenue");
                assertEquals(new BigDecimal("1000.00"), pnh.revenue());
                assertEquals(new BigDecimal("1000.00"), rep.revenue());
            } finally {
                executor.shutdownNow();
            }
        });
    }
}
