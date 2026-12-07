package com.woolu.payment;

import com.woolu.common.References;
import org.springframework.stereotype.Component;

/** Stands in for a real provider until one is connected. No money moves outside Woolu. */
@Component
public class SandboxMobileMoneyGateway implements MobileMoneyGateway {

    @Override
    public Initiation initiate(PaymentIntent intent) {
        String name = switch (intent.getProvider()) {
            case WAVE -> "Wave";
            case QMONEY -> "QMoney";
            case AFRIMONEY -> "Afrimoney";
        };
        return new Initiation("SANDBOX-" + References.digits(10), null,
                "Approve the payment in your " + name + " app");
    }
}
