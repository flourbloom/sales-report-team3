package edu.itc.ip.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;

import edu.itc.ip.ingest.SalesDataGenerator;
import edu.itc.ip.model.MonthlyReport;
import java.nio.file.Path;
import java.time.YearMonth;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ProducerConsumerReportEngineTest {
    private static final YearMonth MONTH = YearMonth.of(2026, 9);

    @TempDir
    static Path dataDir;
    static MonthlyReport expected;

    @BeforeAll
    static void generate() {
        new SalesDataGenerator().generate(MONTH, 300, 42L, dataDir);
        expected = new SequentialReportEngine().generate(MONTH, dataDir);
    }

    @Test
    void boundedBufferEngineMatchesSequentialReport() {
        MonthlyReport actual = new ProducerConsumerReportEngine(4, 4, () -> new BoundedBuffer<>(16))
                .generate(MONTH, dataDir);
        assertMatchesSequential(actual);
    }

    @Test
    void conditionBufferEngineMatchesSequentialReport() {
        MonthlyReport actual = new ProducerConsumerReportEngine(4, 4, () -> new ConditionBuffer<>(16))
                .generate(MONTH, dataDir);
        assertMatchesSequential(actual);
    }

    private static void assertMatchesSequential(MonthlyReport actual) {
        assertEquals(expected.branches(), actual.branches());
        assertEquals(expected.chain(), actual.chain());
        assertEquals(sorted(expected.anomalies()), sorted(actual.anomalies()));
    }

    private static List<String> sorted(List<String> list) {
        return list.stream().sorted().toList();
    }
}
