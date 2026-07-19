package com.fincore.exception;

// ============================================================
// FinCore Custom Exception Hierarchy
// CPS 314 – Demonstrates:
//   - Custom exception types
//   - Exception hierarchy (parent → children)
//   - Checked vs unchecked (all extend RuntimeException here = unchecked)
//   - Exception propagation
// ============================================================

/**
 * Root of all FinCore domain exceptions.
 */
public class FincoreException extends RuntimeException {
    private final String errorCode;

    public FincoreException(String message, String errorCode) {
        super(message);
        this.errorCode = errorCode;
    }

    public FincoreException(String message, String errorCode, Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode;
    }

    public String getErrorCode() { return errorCode; }
}
