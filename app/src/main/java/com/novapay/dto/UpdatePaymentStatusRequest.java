package com.novapay.dto;

import com.novapay.entity.PaymentStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Schema(description = "Simulated processor callback that moves a PENDING payment to COMPLETED or FAILED")
public record UpdatePaymentStatusRequest(

        @Schema(example = "COMPLETED")
        @NotNull(message = "status is required")
        PaymentStatus status,

        @Schema(example = "Insufficient funds (simulated)", description = "Only allowed when status is FAILED")
        @Size(max = 255, message = "failureReason must not exceed 255 characters")
        String failureReason
) {
}
