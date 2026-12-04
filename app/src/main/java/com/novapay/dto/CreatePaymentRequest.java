package com.novapay.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.math.BigDecimal;

@Schema(description = "Request to create a simulated payment")
public record CreatePaymentRequest(

        @Schema(example = "ACC1000001", description = "Sender account (6-34 alphanumeric characters)")
        @NotBlank(message = "senderAccount is required")
        @Pattern(regexp = "^[A-Za-z0-9]{6,34}$", message = "senderAccount must be 6-34 alphanumeric characters")
        String senderAccount,

        @Schema(example = "ACC2000002", description = "Receiver account (6-34 alphanumeric characters)")
        @NotBlank(message = "receiverAccount is required")
        @Pattern(regexp = "^[A-Za-z0-9]{6,34}$", message = "receiverAccount must be 6-34 alphanumeric characters")
        String receiverAccount,

        @Schema(example = "250.75", description = "Amount, at least 0.01, at most 2 decimal places")
        @NotNull(message = "amount is required")
        @DecimalMin(value = "0.01", message = "amount must be at least 0.01")
        @Digits(integer = 15, fraction = 2, message = "amount must have at most 15 integer digits and 2 decimal places")
        BigDecimal amount,

        @Schema(example = "USD", description = "ISO-4217 currency code in upper case")
        @NotBlank(message = "currency is required")
        @Pattern(regexp = "^[A-Z]{3}$", message = "currency must be a 3-letter upper-case ISO-4217 code")
        String currency
) {
}
