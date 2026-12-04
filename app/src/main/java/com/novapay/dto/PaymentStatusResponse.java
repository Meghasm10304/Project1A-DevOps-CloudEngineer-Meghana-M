package com.novapay.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.novapay.entity.Payment;
import com.novapay.entity.PaymentStatus;

import java.time.Instant;
import java.util.UUID;

public record PaymentStatusResponse(
        UUID paymentId,
        PaymentStatus status,
        @JsonInclude(JsonInclude.Include.NON_NULL) String failureReason,
        Instant updatedAt
) {

    public static PaymentStatusResponse from(Payment payment) {
        return new PaymentStatusResponse(
                payment.getId(),
                payment.getStatus(),
                payment.getFailureReason(),
                payment.getUpdatedAt());
    }
}
