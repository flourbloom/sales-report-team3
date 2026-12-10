package edu.itc.ip.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.RepeatedTest;

class BoundedBufferTest {
    private static final int PRODUCERS = 4;
    private static final int CONSUMERS = 4;
    private static final int ITEMS = 25_000;
    private static final long POISON = -1L;

    @RepeatedTest(10)
    void boundedBufferDeliversEveryItemExactlyOnce() {
        verifyEveryItemArrivesOnce(new BoundedBuffer<>(16));
    }

    @RepeatedTest(10)
    void conditionBufferDeliversEveryItemExactlyOnce() {
        verifyEveryItemArrivesOnce(new ConditionBuffer<>(16));
    }

    private void verifyEveryItemArrivesOnce(BlockingBuffer<Long> buffer) {
        AtomicLong received = new AtomicLong();
        assertTimeoutPreemptively(Duration.ofSeconds(20), () -> {
            List<Thread> producers = new ArrayList<>();
            for (int p = 0; p < PRODUCERS; p++) {
                producers.add(Thread.ofPlatform().start(() -> {
                    try {
                        for (long i = 1; i <= ITEMS; i++) {
                            buffer.put(i);
                        }
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                }));
            }
            List<Thread> consumers = new ArrayList<>();
            for (int c = 0; c < CONSUMERS; c++) {
                consumers.add(Thread.ofPlatform().start(() -> {
                    try {
                        for (Long x = buffer.take(); x != POISON; x = buffer.take()) {
                            received.addAndGet(x);
                        }
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                }));
            }
            for (Thread t : producers) {
                t.join();
            }
            for (int c = 0; c < CONSUMERS; c++) {
                buffer.put(POISON);
            }
            for (Thread t : consumers) {
                t.join();
            }
        });
        long perProducer = (long) ITEMS * (ITEMS + 1) / 2;
        assertEquals(PRODUCERS * perProducer, received.get());
    }
}
