package com.woolu.auth;

import com.woolu.config.AppProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class LoggingSmsSender implements SmsSender {

    private final AppProperties props;

    public LoggingSmsSender(AppProperties props) {
        this.props = props;
    }

    @Override
    public void send(String phone, String message) {
        if (props.getOtp().isDevMode()) {
            log.info("[SMS to {}] {}", phone, message);
        } else {
            // No provider connected yet: never log message contents (they can contain codes).
            log.warn("SMS provider not configured; message to {} was not sent", mask(phone));
        }
    }

    private static String mask(String phone) {
        return phone.length() <= 4 ? "****" : "****" + phone.substring(phone.length() - 4);
    }
}
