package com.fincore.exception;

/** Thrown when a debit would bring balance below zero. */
public class InsufficientFundsException extends FincoreException {
    public InsufficientFundsException(String message) {
        super(message, "INSUFFICIENT_FUNDS");
    }
}
