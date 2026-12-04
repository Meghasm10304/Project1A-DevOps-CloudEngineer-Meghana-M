package com.novapay.entity;

/**
 * Lifecycle of a simulated payment. PENDING is the only non-terminal state.
 */
public enum PaymentStatus {
    PENDING,
    COMPLETED,
    FAILED;

    /** A payment may only move from PENDING to COMPLETED or FAILED. */
    public boolean canTransitionTo(PaymentStatus target) {
        return this == PENDING && (target == COMPLETED || target == FAILED);
    }
}
