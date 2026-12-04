package com.novapay.exception;

import com.novapay.entity.PaymentStatus;

/** Requested status change is not allowed from the current status (maps to HTTP 409). */
public class InvalidStatusTransitionException extends RuntimeException {

    public InvalidStatusTransitionException(PaymentStatus from, PaymentStatus to) {
        super("Cannot change payment status from " + from + " to " + to);
    }
}
