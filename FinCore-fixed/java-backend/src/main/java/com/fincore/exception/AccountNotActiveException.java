package com.fincore.exception;

/** Thrown when an operation is attempted on a frozen/closed account. */
public class AccountNotActiveException extends FincoreException {
    public AccountNotActiveException(String accountNumber) {
        super("Account " + accountNumber + " is not active", "ACCOUNT_NOT_ACTIVE");
    }
}
