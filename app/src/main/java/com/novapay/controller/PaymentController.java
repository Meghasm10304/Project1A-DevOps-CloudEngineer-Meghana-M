package com.novapay.controller;

import com.novapay.dto.CreatePaymentRequest;
import com.novapay.dto.PageResponse;
import com.novapay.dto.PaymentResponse;
import com.novapay.dto.PaymentStatusResponse;
import com.novapay.dto.UpdatePaymentStatusRequest;
import com.novapay.entity.PaymentStatus;
import com.novapay.service.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.UUID;

/**
 * HTTP layer only: parsing, validation and response codes. Business rules live in {@link PaymentService}.
 */
@RestController
@RequestMapping("/api/v1/payments")
@Validated
@Tag(name = "Payments", description = "Simulated payments - no real money is moved")
@SecurityRequirement(name = "bearerAuth")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping
    @Operation(summary = "Create a payment",
            description = "Creates a payment in status PENDING and returns it with a generated payment ID.")
    public ResponseEntity<PaymentResponse> createPayment(@Valid @RequestBody CreatePaymentRequest request) {
        PaymentResponse created = paymentService.createPayment(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequestUri()
                .path("/{id}")
                .buildAndExpand(created.paymentId())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping("/{paymentId}")
    @Operation(summary = "Get payment details by payment ID")
    public PaymentResponse getPayment(@PathVariable("paymentId") UUID paymentId) {
        return paymentService.getPayment(paymentId);
    }

    @GetMapping("/{paymentId}/status")
    @Operation(summary = "Get the current status of a payment")
    public PaymentStatusResponse getPaymentStatus(@PathVariable("paymentId") UUID paymentId) {
        return paymentService.getPaymentStatus(paymentId);
    }

    @PatchMapping("/{paymentId}/status")
    @Operation(summary = "Update payment status (simulated processor callback)",
            description = "Allowed transitions: PENDING -> COMPLETED and PENDING -> FAILED. "
                    + "COMPLETED and FAILED are final (HTTP 409 otherwise).")
    public PaymentResponse updatePaymentStatus(@PathVariable("paymentId") UUID paymentId,
                                               @Valid @RequestBody UpdatePaymentStatusRequest request) {
        return paymentService.updateStatus(paymentId, request);
    }

    @GetMapping
    @Operation(summary = "Payment history (paginated, newest first)",
            description = "Optional filter by status. Page index starts at 0; maximum page size is 100.")
    public PageResponse<PaymentResponse> listPayments(
            @RequestParam(name = "status", required = false) PaymentStatus status,
            @RequestParam(name = "page", defaultValue = "0")
            @Min(value = 0, message = "page must be 0 or greater") int page,
            @RequestParam(name = "size", defaultValue = "20")
            @Min(value = 1, message = "size must be at least 1")
            @Max(value = 100, message = "size must not exceed 100") int size) {
        return paymentService.listPayments(status, page, size);
    }
}
