package com.woolu.payment;

/**
 * A mobile money provider or aggregator (e.g. Modem Pay). Implement this for the real provider:
 * initiate asks the payer to approve, and the provider later calls our webhook with the result.
 */
public interface MobileMoneyGateway {

    Initiation initiate(PaymentIntent intent);

    record Initiation(String providerReference, String checkoutUrl, String message) {
    }
}
