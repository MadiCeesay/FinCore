package com.fincore.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

/**
 * AnalyticsService
 * Bridges Java backend to Python analytics microservice.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AnalyticsService {

    @Value("${fincore.analytics.url:http://python-analytics:5000}")
    private String analyticsUrl;

    private final RestTemplate restTemplate;

    public Map<?, ?> getAccountAnalytics(String accountNumber) {
        log.info("Fetching analytics for account {}", accountNumber);
        try {
            return restTemplate.getForObject(
                analyticsUrl + "/analytics/account/" + accountNumber, Map.class);
        } catch (Exception e) {
            log.warn("Analytics service unavailable: {}", e.getMessage());
            return Map.of("status", "unavailable");
        }
    }

    public Map<?, ?> getSummary() {
        log.info("Fetching analytics summary");
        try {
            return restTemplate.getForObject(analyticsUrl + "/analytics/summary", Map.class);
        } catch (Exception e) {
            log.warn("Analytics service unavailable: {}", e.getMessage());
            return Map.of("status", "unavailable");
        }
    }
}
