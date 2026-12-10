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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import io.micrometer.core.instrument.MeterRegistry;
import org.junit.jupiter.api.BeforeEach;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock
    private PaymentRepository paymentRepository;

    private MeterRegistry meterRegistry;
    private PaymentService paymentService;

    @BeforeEach
    void setUp() {
        meterRegistry = new SimpleMeterRegistry();
        paymentService = new PaymentService(paymentRepository, meterRegistry);
    }

    private static Payment payment(UUID id, PaymentStatus status) {
        Payment p = new Payment("ACC100001", "ACC200002", new BigDecimal("100.00"), "USD");
        ReflectionTestUtils.setField(p, "id", id);
        p.setStatus(status);
        return p;
    }

    private static CreatePaymentRequest request(String sender, String receiver, String amount, String currency) {
        return new CreatePaymentRequest(sender, receiver, new BigDecimal(amount), currency);
    }

    // ---------- createPayment ----------

    @Test
    void createPayment_savesPendingPaymentAndReturnsGeneratedId() {
        UUID generatedId = UUID.randomUUID();
        when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> {
            Payment p = invocation.getArgument(0);
            ReflectionTestUtils.setField(p, "id", generatedId);
            return p;
        });

        PaymentResponse response = paymentService.createPayment(request("ACC100001", "ACC200002", "250.75", "USD"));

        ArgumentCaptor<Payment> captor = ArgumentCaptor.forClass(Payment.class);
        verify(paymentRepository).save(captor.capture());
        Payment saved = captor.getValue();
        assertThat(saved.getStatus()).isEqualTo(PaymentStatus.PENDING);
        assertThat(saved.getSenderAccount()).isEqualTo("ACC100001");
        assertThat(saved.getReceiverAccount()).isEqualTo("ACC200002");
        assertThat(saved.getCurrency()).isEqualTo("USD");

        assertThat(response.paymentId()).isEqualTo(generatedId);
        assertThat(response.status()).isEqualTo(PaymentStatus.PENDING);
        assertThat(response.amount()).isEqualByComparingTo("250.75");
    }

    @Test
    void createPayment_normalizesAmountToTwoDecimalPlaces() {
        when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> invocation.getArgument(0));

        PaymentResponse response = paymentService.createPayment(request("ACC100001", "ACC200002", "100.5", "EUR"));

        assertThat(response.amount().scale()).isEqualTo(2);
        assertThat(response.amount()).isEqualByComparingTo("100.50");
    }

    @Test
    void createPayment_rejectsSameSenderAndReceiverIgnoringCase() {
        assertThatThrownBy(() -> paymentService.createPayment(request("ACC100001", "acc100001", "10.00", "USD")))
                .isInstanceOf(InvalidPaymentException.class)
                .hasMessageContaining("must be different");
        verify(paymentRepository, never()).save(any());
    }

    @Test
    void createPayment_rejectsUnknownCurrency() {
        assertThatThrownBy(() -> paymentService.createPayment(request("ACC100001", "ACC200002", "10.00", "ZZZ")))
                .isInstanceOf(InvalidPaymentException.class)
                .hasMessageContaining("Unsupported currency");
        verify(paymentRepository, never()).save(any());
    }

    @Test
    void createPayment_rejectsMoreThanTwoDecimalPlaces() {
        assertThatThrownBy(() -> paymentService.createPayment(request("ACC100001", "ACC200002", "10.001", "USD")))
                .isInstanceOf(InvalidPaymentException.class)
                .hasMessageContaining("2 decimal places");
        verify(paymentRepository, never()).save(any());
    }

    @Test
    void createPayment_recordsAttemptAndPendingPayment() {
        when(paymentRepository.save(any(Payment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        paymentService.createPayment(request("ACC100001", "ACC200002", "100.00", "USD"));

        assertThat(meterRegistry.counter("novapay.payment.attempts",
                "outcome", "attempted").count()).isEqualTo(1);
        assertThat(meterRegistry.counter("novapay.payments.created",
                "status", "pending").count()).isEqualTo(1);
        assertThat(meterRegistry.timer("novapay.payment.creation.duration").count()).isEqualTo(1);
    }

    @Test
    void createPayment_recordsCreationError() {
        assertThatThrownBy(() -> paymentService.createPayment(
                request("ACC100001", "ACC100001", "100.00", "USD")))
                .isInstanceOf(InvalidPaymentException.class);

        assertThat(meterRegistry.counter("novapay.payment.attempts",
                "outcome", "attempted").count()).isEqualTo(1);
        assertThat(meterRegistry.counter("novapay.payment.creation.errors").count()).isEqualTo(1);
        assertThat(meterRegistry.counter("novapay.payments.created",
                "status", "pending").count()).isZero();
    }

    @Test
    void updateStatus_recordsCompletedPayment() {
        UUID id = UUID.randomUUID();
        when(paymentRepository.findById(id))
                .thenReturn(Optional.of(payment(id, PaymentStatus.PENDING)));
        when(paymentRepository.save(any(Payment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        paymentService.updateStatus(id,
                new UpdatePaymentStatusRequest(PaymentStatus.COMPLETED, null));

        assertThat(meterRegistry.counter("novapay.payments.completed").count()).isEqualTo(1);
        assertThat(meterRegistry.counter("novapay.payments.failed").count()).isZero();
    }

    // ---------- get ----------

    @Test
    void getPayment_returnsPaymentWhenFound() {
        UUID id = UUID.randomUUID();
        when(paymentRepository.findById(id)).thenReturn(Optional.of(payment(id, PaymentStatus.PENDING)));

        PaymentResponse response = paymentService.getPayment(id);

        assertThat(response.paymentId()).isEqualTo(id);
        assertThat(response.status()).isEqualTo(PaymentStatus.PENDING);
    }

    @Test
    void getPayment_throwsWhenNotFound() {
        UUID id = UUID.randomUUID();
        when(paymentRepository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> paymentService.getPayment(id))
                .isInstanceOf(PaymentNotFoundException.class)
                .hasMessageContaining(id.toString());
    }

    @Test
    void getPaymentStatus_returnsCurrentStatus() {
        UUID id = UUID.randomUUID();
        when(paymentRepository.findById(id)).thenReturn(Optional.of(payment(id, PaymentStatus.COMPLETED)));

        PaymentStatusResponse response = paymentService.getPaymentStatus(id);

        assertThat(response.paymentId()).isEqualTo(id);
        assertThat(response.status()).isEqualTo(PaymentStatus.COMPLETED);
    }

    // ---------- updateStatus ----------

    @Test
    void updateStatus_movesPendingToCompleted() {
        UUID id = UUID.randomUUID();
        when(paymentRepository.findById(id)).thenReturn(Optional.of(payment(id, PaymentStatus.PENDING)));
        when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> invocation.getArgument(0));

        PaymentResponse response = paymentService.updateStatus(id,
                new UpdatePaymentStatusRequest(PaymentStatus.COMPLETED, null));

        assertThat(response.status()).isEqualTo(PaymentStatus.COMPLETED);
        assertThat(response.failureReason()).isNull();
    }

    @Test
    void updateStatus_movesPendingToFailedWithReason() {
        UUID id = UUID.randomUUID();
        when(paymentRepository.findById(id)).thenReturn(Optional.of(payment(id, PaymentStatus.PENDING)));
        when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> invocation.getArgument(0));

        PaymentResponse response = paymentService.updateStatus(id,
                new UpdatePaymentStatusRequest(PaymentStatus.FAILED, "  Insufficient funds  "));

        assertThat(response.status()).isEqualTo(PaymentStatus.FAILED);
        assertThat(response.failureReason()).isEqualTo("Insufficient funds");
        assertThat(meterRegistry.counter("novapay.payments.failed").count()).isEqualTo(1);
        assertThat(meterRegistry.counter("novapay.payments.completed").count()).isZero();
    }

    @Test
    void updateStatus_rejectsChangeOfTerminalStatus() {
        UUID id = UUID.randomUUID();
        when(paymentRepository.findById(id)).thenReturn(Optional.of(payment(id, PaymentStatus.COMPLETED)));

        assertThatThrownBy(() -> paymentService.updateStatus(id,
                new UpdatePaymentStatusRequest(PaymentStatus.FAILED, null)))
                .isInstanceOf(InvalidStatusTransitionException.class)
                .hasMessageContaining("COMPLETED")
                .hasMessageContaining("FAILED");
        verify(paymentRepository, never()).save(any());
    }

    @Test
    void updateStatus_rejectsPendingToPending() {
        UUID id = UUID.randomUUID();
        when(paymentRepository.findById(id)).thenReturn(Optional.of(payment(id, PaymentStatus.PENDING)));

        assertThatThrownBy(() -> paymentService.updateStatus(id,
                new UpdatePaymentStatusRequest(PaymentStatus.PENDING, null)))
                .isInstanceOf(InvalidStatusTransitionException.class);
    }

    @Test
    void updateStatus_rejectsFailureReasonForCompletedPayment() {
        UUID id = UUID.randomUUID();
        when(paymentRepository.findById(id)).thenReturn(Optional.of(payment(id, PaymentStatus.PENDING)));

        assertThatThrownBy(() -> paymentService.updateStatus(id,
                new UpdatePaymentStatusRequest(PaymentStatus.COMPLETED, "should not be here")))
                .isInstanceOf(InvalidPaymentException.class)
                .hasMessageContaining("only allowed when status is FAILED");
        verify(paymentRepository, never()).save(any());
    }

    @Test
    void updateStatus_throwsWhenPaymentNotFound() {
        UUID id = UUID.randomUUID();
        when(paymentRepository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> paymentService.updateStatus(id,
                new UpdatePaymentStatusRequest(PaymentStatus.COMPLETED, null)))
                .isInstanceOf(PaymentNotFoundException.class);
    }

    // ---------- history ----------

    @Test
    void listPayments_withoutStatusUsesFindAllWithNewestFirstSort() {
        UUID id = UUID.randomUUID();
        when(paymentRepository.findAll(any(Pageable.class))).thenAnswer(invocation -> {
            Pageable pageable = invocation.getArgument(0);
            return new PageImpl<>(List.of(payment(id, PaymentStatus.PENDING)), pageable, 1);
        });

        PageResponse<PaymentResponse> response = paymentService.listPayments(null, 0, 20);

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(paymentRepository).findAll(captor.capture());
        assertThat(captor.getValue().getPageNumber()).isZero();
        assertThat(captor.getValue().getPageSize()).isEqualTo(20);
        assertThat(captor.getValue().getSort().getOrderFor("createdAt")).isNotNull();
        assertThat(captor.getValue().getSort().getOrderFor("createdAt").isDescending()).isTrue();

        assertThat(response.content()).hasSize(1);
        assertThat(response.totalElements()).isEqualTo(1);
        assertThat(response.totalPages()).isEqualTo(1);
        assertThat(response.first()).isTrue();
        assertThat(response.last()).isTrue();
    }

    @Test
    void listPayments_withStatusUsesFindByStatus() {
        when(paymentRepository.findByStatus(any(PaymentStatus.class), any(Pageable.class)))
                .thenAnswer(invocation -> new PageImpl<Payment>(List.of(), invocation.getArgument(1), 0));

        PageResponse<PaymentResponse> response = paymentService.listPayments(PaymentStatus.FAILED, 2, 10);

        verify(paymentRepository).findByStatus(any(PaymentStatus.class), any(Pageable.class));
        verify(paymentRepository, never()).findAll(any(Pageable.class));
        assertThat(response.content()).isEmpty();
        assertThat(response.page()).isEqualTo(2);
        assertThat(response.size()).isEqualTo(10);
    }
}
