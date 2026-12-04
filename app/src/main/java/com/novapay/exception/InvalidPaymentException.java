package com.novapay.exception;

/** Business-rule violation on otherwise well-formed input (maps to HTTP 400). */
public class InvalidPaymentException extends RuntimeException {

    public InvalidPaymentException(String message) {
        super(message);
    }
}
