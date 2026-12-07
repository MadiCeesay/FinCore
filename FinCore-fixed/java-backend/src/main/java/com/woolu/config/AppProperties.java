package com.woolu.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** All Woolu settings, bound from the "woolu" section of application.yml. */
@Getter
@Setter
@ConfigurationProperties(prefix = "woolu")
public class AppProperties {

    private Jwt jwt = new Jwt();
    private Otp otp = new Otp();
    private Pin pin = new Pin();
    private Transfers transfers = new Transfers();
    private Limits limits = new Limits();
    private Payments payments = new Payments();
    private Fx fx = new Fx();
    private Banks banks = new Banks();
    private boolean seedDemoData = false;
    /** Origins allowed to call the API from a browser (web dashboard, Expo web). */
    private List<String> corsAllowedOrigins = new ArrayList<>(List.of("*"));

    @Getter
    @Setter
    public static class Jwt {
        /** HMAC secret, at least 32 characters. Required. */
        private String secret = "";
        private String issuer = "woolu";
        private Duration accessTtl = Duration.ofMinutes(30);
        private Duration refreshTtl = Duration.ofDays(30);
        private Duration setupTtl = Duration.ofMinutes(10);
    }

    @Getter
    @Setter
    public static class Otp {
        /** When true, every code is 123456 and nothing is sent. Never enable in production. */
        private boolean devMode = false;
        private Duration ttl = Duration.ofMinutes(5);
        private int maxAttempts = 5;
        private Duration resendCooldown = Duration.ofSeconds(60);
    }

    @Getter
    @Setter
    public static class Pin {
        private int maxAttempts = 5;
        private Duration lockDuration = Duration.ofMinutes(15);
    }

    @Getter
    @Setter
    public static class Transfers {
        /** Transfers between different institutions need a licensed settlement partner. */
        private boolean crossInstitutionEnabled = false;
    }

    @Getter
    @Setter
    public static class Limits {
        private BigDecimal tier1PerTransaction = new BigDecimal("10000");
        private BigDecimal tier2PerTransaction = new BigDecimal("50000");
    }

    @Getter
    @Setter
    public static class Payments {
        /** Sandbox: mobile money deposits complete immediately without a real provider. */
        private boolean sandboxAutoComplete = true;
        /** Shared secret used to verify provider webhooks (HMAC-SHA256 of the raw body). */
        private String webhookSecret = "";
    }

    @Getter
    @Setter
    public static class Fx {
        /** Indicative rates: units of GMD for one unit of the currency. Empty until a rate source is connected. */
        private Map<String, BigDecimal> rates = new LinkedHashMap<>();
    }

    @Getter
    @Setter
    public static class Banks {
        /** Partner banks members can link: code -> display name. Empty until partnerships are signed. */
        private Map<String, String> partners = new LinkedHashMap<>();
    }
}
