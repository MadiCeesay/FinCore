package com.fincore.controller;

import com.fincore.concurrency.TransactionProcessor;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * MetricsController – exposes concurrency processor stats (Week 3 benchmark).
 */
@RestController
@RequestMapping("/api/metrics")
@RequiredArgsConstructor
public class MetricsController {

    private final TransactionProcessor processor;

    @GetMapping("/processor")
    public ResponseEntity<TransactionProcessor.ProcessorStats> getStats() {
        return ResponseEntity.ok(processor.getStats());
    }

    @PostMapping("/processor/start")
    public ResponseEntity<String> start() {
        processor.start();
        return ResponseEntity.ok("Processor started");
    }

    @PostMapping("/processor/stop")
    public ResponseEntity<String> stop() {
        processor.stop();
        return ResponseEntity.ok("Processor stopped");
    }
}
