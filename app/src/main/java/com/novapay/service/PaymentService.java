package com.novapay.service;

import com.novapay.dto.CreatePaymentRequest;
import com.novapay.dto.PageResponse;
import com.novapay.dto.PaymentResponse;
import com.novapay.dto.PaymentStatusResponse;
import com.novapay.dto.UpdatePaymentStatusRequest;
import com.novapay.entity.Payment;
import com.novapay.entity.PaymentStatus;
import com.novapay.exception.InvalidPaymentException;
import com.novapay.exception.InvalidStatusTransitionException;
import com.novapay.exception.PaymentNotFoundException;
import com.novapay.repository.PaymentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Currency;
import java.util.UUID;

/**
 * Business logic for the simulated payments domain. No real money is ever moved.
 * Account numbers are deliberately not written to logs.
 */
@Service
public class PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);

    private final MeterRegistry meterRegistry;
    private final Timer paymentCreationTimer;

    private static final Sort HISTORY_SORT =
            Sort.by(Sort.Direction.DESC, "createdAt").and(Sort.by(Sort.Direction.ASC, "id"));

    private final PaymentRepository paymentRepository;

    public PaymentService(PaymentRepository paymentRepository, MeterRegistry meterRegistry) {
        this.paymentRepository = paymentRepository;
        this.meterRegistry = meterRegistry;
        this.paymentCreationTimer = Timer.builder("novapay.payment.creation.duration")
                .description("Time spent processing payment creation attempts")
                .register(meterRegistry);
    }

    @Transactional
    public PaymentResponse createPayment(CreatePaymentRequest request) {
        return paymentCreationTimer.record(() -> {
            meterRegistry.counter("novapay.payment.attempts",
                    "outcome", "attempted").increment();

            try {
                if (request.senderAccount().equalsIgnoreCase(request.receiverAccount())) {
                    throw new InvalidPaymentException(
                            "senderAccount and receiverAccount must be different");
                }

                validateCurrency(request.currency());
                BigDecimal amount = normalizeAmount(request.amount());

                Payment payment = new Payment(request.senderAccount(), request.receiverAccount(),
                        amount, request.currency());
                Payment saved = paymentRepository.save(payment);

                meterRegistry.counter("novapay.payments.created",
                        "status", "pending").increment();

                log.info("Payment created id={} status={} currency={}",
                        saved.getId(), saved.getStatus(), saved.getCurrency());

                return PaymentResponse.from(saved);
            } catch (RuntimeException ex) {
                meterRegistry.counter("novapay.payment.creation.errors").increment();
                throw ex;
            }
        });
    }

    @Transactional(readOnly = true)
    public PaymentResponse getPayment(UUID paymentId) {
        return PaymentResponse.from(findOrThrow(paymentId));
    }

    @Transactional(readOnly = true)
    public PaymentStatusResponse getPaymentStatus(UUID paymentId) {
        return PaymentStatusResponse.from(findOrThrow(paymentId));
    }

    @Transactional(readOnly = true)
    public PageResponse<PaymentResponse> listPayments(PaymentStatus status, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, HISTORY_SORT);
        Page<Payment> result = (status == null)
                ? paymentRepository.findAll(pageable)
                : paymentRepository.findByStatus(status, pageable);
        return PageResponse.from(result.map(PaymentResponse::from));
    }

    /**
     * Simulates the callback of a payment processor: PENDING -> COMPLETED or FAILED.
     * Terminal states cannot be changed again.
     */
    @Transactional
    public PaymentResponse updateStatus(UUID paymentId, UpdatePaymentStatusRequest request) {
        Payment payment = findOrThrow(paymentId);
        PaymentStatus current = payment.getStatus();
        PaymentStatus target = request.status();

        if (!current.canTransitionTo(target)) {
            throw new InvalidStatusTransitionException(current, target);
        }

        String reason = request.failureReason() == null ? null : request.failureReason().trim();
        if (reason != null && reason.isEmpty()) {
            reason = null;
        }
        if (target != PaymentStatus.FAILED && reason != null) {
            throw new InvalidPaymentException("failureReason is only allowed when status is FAILED");
        }

        payment.setStatus(target);
        payment.setFailureReason(target == PaymentStatus.FAILED ? reason : null);
        Payment saved = paymentRepository.save(payment);

        if (target == PaymentStatus.COMPLETED) {
            meterRegistry.counter("novapay.payments.completed").increment();
        } else if (target == PaymentStatus.FAILED) {
            meterRegistry.counter("novapay.payments.failed").increment();
        }

        log.info("Payment status updated id={} {} -> {}", paymentId, current, target);
        return PaymentResponse.from(saved);
    }

    private Payment findOrThrow(UUID paymentId) {
        return paymentRepository.findById(paymentId)
                .orElseThrow(() -> new PaymentNotFoundException(paymentId));
    }

    private static void validateCurrency(String code) {
        try {
            Currency.getInstance(code);
        } catch (IllegalArgumentException ex) {
            throw new InvalidPaymentException("Unsupported currency code: " + code);
        }
    }

    private static BigDecimal normalizeAmount(BigDecimal amount) {
        try {
            return amount.setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException ex) {
            throw new InvalidPaymentException("amount must have at most 2 decimal places");
        }
    }
}
