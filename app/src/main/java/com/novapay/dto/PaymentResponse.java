package com.novapay.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.novapay.entity.Payment;
import com.novapay.entity.PaymentStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record PaymentResponse(
        UUID paymentId,
        String senderAccount,
        String receiverAccount,
        BigDecimal amount,
        String currency,
        PaymentStatus status,
        @JsonInclude(JsonInclude.Include.NON_NULL) String failureReason,
        Instant createdAt,
        Instant updatedAt
) {

    public static PaymentResponse from(Payment payment) {
        return new PaymentResponse(
                payment.getId(),
                payment.getSenderAccount(),
                payment.getReceiverAccount(),
                payment.getAmount(),
                payment.getCurrency(),
                payment.getStatus(),
                payment.getFailureReason(),
                payment.getCreatedAt(),
                payment.getUpdatedAt());
    }
}
