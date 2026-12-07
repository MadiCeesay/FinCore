package com.woolu.auth;

/** Sends SMS. Replace LoggingSmsSender with a real provider before launch. */
public interface SmsSender {

    void send(String phone, String message);
}
