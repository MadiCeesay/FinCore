package com.fincore;

import com.fincore.concurrency.TransactionProcessor;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Concurrency stress test for TransactionProcessor.
 * Week 3: "Stress testing results for concurrency components"
 */
class TransactionProcessorStressTest {

    private TransactionProcessor processor;

    @BeforeEach
    void setUp() {
        processor = new TransactionProcessor();
        processor.start();
    }

    @AfterEach
    void tearDown() {
        processor.stop();
    }

    @Test
    @DisplayName("Stress test: submit 50 tasks concurrently, all processed")
    void stressTest_50ConcurrentTasks() throws InterruptedException {
        int taskCount = 50;
        AtomicInteger handledCount = new AtomicInteger(0);
        CountDownLatch latch = new CountDownLatch(taskCount);

        for (int i = 0; i < taskCount; i++) {
            String ref = UUID.randomUUID().toString();
            TransactionProcessor.TransactionTask task =
                    new TransactionProcessor.TransactionTask(
                            ref, "FIN" + i, 100.0, "DEPOSIT",
                            t -> {
                                handledCount.incrementAndGet();
                                latch.countDown();
                            }
                    );
            processor.submit(task);
        }

        boolean completed = latch.await(10, TimeUnit.SECONDS);
        assertThat(completed).isTrue();
        assertThat(handledCount.get()).isEqualTo(taskCount);

        TransactionProcessor.ProcessorStats stats = processor.getStats();
        System.out.println("=== Stress Test Results ===");
        System.out.println("Processed:     " + stats.processed());
        System.out.println("Failed:        " + stats.failed());
        System.out.println("Avg Latency:   " + stats.avgLatencyMs() + " ms");
        System.out.println("Queue Depth:   " + stats.queueDepth());
    }
}
