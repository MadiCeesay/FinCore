package com.woolu.common;

import com.woolu.auth.SmsSender;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** Sends SMS receipts only after the money movement has committed. */
@Component
public class Notifier {

    private final SmsSender sms;

    public Notifier(SmsSender sms) {
        this.sms = sms;
    }

    public void smsAfterCommit(String phone, String message) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    sms.send(phone, message);
                }
            });
        } else {
            sms.send(phone, message);
        }
    }
}
