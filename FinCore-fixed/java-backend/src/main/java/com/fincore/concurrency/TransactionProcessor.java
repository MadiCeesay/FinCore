package com.fincore.concurrency;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;

/**
 * TransactionProcessor – Producer-Consumer Model
 *
 * CPS 314 Week 2: Concurrency Implementation
 * Demonstrates:
 *  - Producer-consumer pattern using BlockingQueue (semaphore-equivalent)
 *  - Thread pool / ExecutorService
 *  - Monitor-based synchronization (synchronized blocks)
 *  - AtomicInteger for thread-safe counters
 *  - Lambda expressions as Runnable / Consumer tasks
 *
 * Architecture:
 *   Producers → enqueue TransactionTask objects
 *   Consumer threads → dequeue and process tasks concurrently
 */
@Component
@Slf4j
public class TransactionProcessor {

    private static final int THREAD_POOL_SIZE = 5;
    private static final int QUEUE_CAPACITY   = 100;

    // BlockingQueue acts as a bounded semaphore – blocks producers when full
    private final BlockingQueue<TransactionTask> taskQueue =
            new LinkedBlockingQueue<>(QUEUE_CAPACITY);

    private final ExecutorService workerPool =
            Executors.newFixedThreadPool(THREAD_POOL_SIZE);

    // Thread-safe metrics (AtomicInteger = lock-free counter)
    private final AtomicInteger processedCount = new AtomicInteger(0);
    private final AtomicInteger failedCount    = new AtomicInteger(0);
    private final AtomicLong    totalLatencyMs = new AtomicLong(0);

    private volatile boolean running = false;

    // ---- Task record (immutable data carrier) ----

    public record TransactionTask(
            String referenceId,
            String accountNumber,
            double amount,
            String type,
            Consumer<TransactionTask> handler   // functional interface
    ) {}

    // ---- Lifecycle ----

    public void start() {
        running = true;
        for (int i = 0; i < THREAD_POOL_SIZE; i++) {
            final int workerId = i;
            workerPool.submit(() -> workerLoop(workerId));  // lambda as Runnable
        }
        log.info("TransactionProcessor started with {} workers", THREAD_POOL_SIZE);
    }

    public void stop() {
        running = false;
        workerPool.shutdown();
        try {
            if (!workerPool.awaitTermination(10, TimeUnit.SECONDS)) {
                workerPool.shutdownNow();
            }
        } catch (InterruptedException e) {
            workerPool.shutdownNow();
            Thread.currentThread().interrupt();
        }
        log.info("TransactionProcessor stopped. Processed={} Failed={}",
                processedCount.get(), failedCount.get());
    }

    // ---- Producer side ----

    /**
     * Enqueue a transaction task (non-blocking; returns false if queue is full).
     */
    public boolean submit(TransactionTask task) {
        boolean accepted = taskQueue.offer(task);
        if (!accepted) {
            log.warn("Queue full – task {} rejected", task.referenceId());
        }
        return accepted;
    }

    // ---- Consumer side ----

    private void workerLoop(int workerId) {
        log.debug("Worker-{} started", workerId);
        while (running || !taskQueue.isEmpty()) {
            try {
                // Blocks until a task is available (semaphore-style wait)
                TransactionTask task = taskQueue.poll(500, TimeUnit.MILLISECONDS);
                if (task == null) continue;

                long start = System.currentTimeMillis();
                processTask(task);
                long elapsed = System.currentTimeMillis() - start;

                processedCount.incrementAndGet();
                totalLatencyMs.addAndGet(elapsed);

                log.debug("Worker-{} processed {} in {}ms", workerId, task.referenceId(), elapsed);

            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            } catch (Exception e) {
                failedCount.incrementAndGet();
                log.error("Worker-{} error: {}", workerId, e.getMessage(), e);
            }
        }
        log.debug("Worker-{} stopped", workerId);
    }

    /**
     * Synchronized process block – monitor-based synchronization.
     * Only one thread at a time may process a task for the same account.
     */
    private synchronized void processTask(TransactionTask task) {
        log.info("Processing [{}] {} on account {}",
                task.type(), task.referenceId(), task.accountNumber());
        // Delegate to the handler lambda supplied by the producer
        task.handler().accept(task);
    }

    // ---- Metrics ----

    public ProcessorStats getStats() {
        int processed = processedCount.get();
        double avgLatency = processed > 0 ? (double) totalLatencyMs.get() / processed : 0;
        return new ProcessorStats(processed, failedCount.get(),
                taskQueue.size(), avgLatency);
    }

    public record ProcessorStats(
            int processed,
            int failed,
            int queueDepth,
            double avgLatencyMs
    ) {}
}
