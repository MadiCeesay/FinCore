package com.fincore;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.web.client.RestTemplate;

/**
 * FinCore Micro-Banking Platform
 * CPS 314 – Organization of Programming Languages
 *
 * Multi-paradigm enterprise application:
 *   Module A → Java (OOP, Generics, Concurrency, ADTs)
 *   Module B → Python (Functional analytics via REST API bridge)
 */
@SpringBootApplication
@EnableCaching
@EnableAsync
public class FinCoreApplication {

    public static void main(String[] args) {
        SpringApplication.run(FinCoreApplication.class, args);
    }

    @Bean
    public RestTemplate restTemplate() {
        return new RestTemplate();
    }
}
