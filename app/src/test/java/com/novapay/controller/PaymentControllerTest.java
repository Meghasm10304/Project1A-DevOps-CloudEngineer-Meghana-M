package com.novapay.controller;

import com.novapay.config.SecurityConfig;
import com.novapay.dto.PageResponse;
import com.novapay.dto.PaymentResponse;
import com.novapay.dto.PaymentStatusResponse;
import com.novapay.entity.PaymentStatus;
import com.novapay.exception.InvalidPaymentException;
import com.novapay.exception.InvalidStatusTransitionException;
import com.novapay.exception.PaymentNotFoundException;
import com.novapay.service.PaymentService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Import(SecurityConfig.class)
@WebMvcTest(PaymentController.class)
@WithMockUser
class PaymentControllerTest {

    private static final String BASE = "/api/v1/payments";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PaymentService paymentService;

    // Prevent the MVC slice test from trying to discover a live Keycloak server.
    @MockitoBean
    private JwtDecoder jwtDecoder;

    private static RequestPostProcessor authenticatedJwt() {
        return SecurityMockMvcRequestPostProcessors.jwt()
                .jwt(jwt -> jwt
                        .subject("controller-test-user")
                        .claim("preferred_username", "controller-test"));
    }

    private static PaymentResponse sample(UUID id, PaymentStatus status) {
        Instant now = Instant.parse("2026-01-15T10:15:30Z");
        return new PaymentResponse(id, "ACC100001", "ACC200002", new BigDecimal("250.75"),
                "USD", status, null, now, now);
    }

    private static final String VALID_BODY = """
            {"senderAccount":"ACC100001","receiverAccount":"ACC200002","amount":250.75,"currency":"USD"}
            """;

    @Test
    @WithAnonymousUser
    void paymentEndpoints_requireAuthentication() throws Exception {
        mockMvc.perform(get(BASE))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(paymentService);
    }

    // ---------- POST /api/v1/payments ----------

    @Test
    void createPayment_returns201WithLocationHeader() throws Exception {
        UUID id = UUID.randomUUID();
        when(paymentService.createPayment(any())).thenReturn(sample(id, PaymentStatus.PENDING));

        mockMvc.perform(post(BASE).with(authenticatedJwt()).contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", org.hamcrest.Matchers.endsWith(BASE + "/" + id)))
                .andExpect(jsonPath("$.paymentId").value(id.toString()))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.amount").value(250.75))
                .andExpect(jsonPath("$.currency").value("USD"));
    }

    @Test
    void createPayment_returns400WithViolationsForInvalidFields() throws Exception {
        String invalid = """
                {"senderAccount":"","receiverAccount":"AB","amount":-5,"currency":"usd"}
                """;

        mockMvc.perform(post(BASE).with(authenticatedJwt()).contentType(MediaType.APPLICATION_JSON).content(invalid))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.path").value(BASE))
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.violations[?(@.field=='senderAccount')]").exists())
                .andExpect(jsonPath("$.violations[?(@.field=='receiverAccount')]").exists())
                .andExpect(jsonPath("$.violations[?(@.field=='amount')]").exists())
                .andExpect(jsonPath("$.violations[?(@.field=='currency')]").exists());
        verifyNoInteractions(paymentService);
    }

    @Test
    void createPayment_returns400WhenRequiredFieldsMissing() throws Exception {
        mockMvc.perform(post(BASE).with(authenticatedJwt()).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.violations[?(@.field=='amount')].message")
                        .value(org.hamcrest.Matchers.hasItem("amount is required")));
    }

    @Test
    void createPayment_returns400ForZeroAmount() throws Exception {
        String zero = """
                {"senderAccount":"ACC100001","receiverAccount":"ACC200002","amount":0,"currency":"USD"}
                """;

        mockMvc.perform(post(BASE).with(authenticatedJwt()).contentType(MediaType.APPLICATION_JSON).content(zero))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.violations[?(@.field=='amount')]").exists());
    }

    @Test
    void createPayment_returns400ForMalformedJson() throws Exception {
        mockMvc.perform(post(BASE).with(authenticatedJwt()).contentType(MediaType.APPLICATION_JSON).content("{not-json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Malformed JSON request or invalid field value"));
    }

    @Test
    void createPayment_returns400WhenBusinessRuleFails() throws Exception {
        when(paymentService.createPayment(any()))
                .thenThrow(new InvalidPaymentException("senderAccount and receiverAccount must be different"));

        mockMvc.perform(post(BASE).with(authenticatedJwt()).contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("senderAccount and receiverAccount must be different"));
    }

    @Test
    void createPayment_returns415ForUnsupportedMediaType() throws Exception {
        mockMvc.perform(post(BASE).with(authenticatedJwt()).contentType(MediaType.TEXT_PLAIN).content("hello"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.status").value(415));
    }

    // ---------- GET /api/v1/payments/{id} ----------

    @Test
    void getPayment_returns200() throws Exception {
        UUID id = UUID.randomUUID();
        when(paymentService.getPayment(id)).thenReturn(sample(id, PaymentStatus.PENDING));

        mockMvc.perform(get(BASE + "/" + id).with(authenticatedJwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paymentId").value(id.toString()))
                .andExpect(jsonPath("$.senderAccount").value("ACC100001"));
    }

    @Test
    void getPayment_returns404WhenUnknown() throws Exception {
        UUID id = UUID.randomUUID();
        when(paymentService.getPayment(id)).thenThrow(new PaymentNotFoundException(id));

        mockMvc.perform(get(BASE + "/" + id).with(authenticatedJwt()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("Payment not found: " + id))
                .andExpect(jsonPath("$.path").value(BASE + "/" + id));
    }

    @Test
    void getPayment_returns400ForMalformedUuid() throws Exception {
        mockMvc.perform(get(BASE + "/not-a-uuid").with(authenticatedJwt()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid value for parameter 'paymentId'"));
    }

    // ---------- status ----------

    @Test
    void getPaymentStatus_returns200() throws Exception {
        UUID id = UUID.randomUUID();
        when(paymentService.getPaymentStatus(id)).thenReturn(
                new PaymentStatusResponse(id, PaymentStatus.COMPLETED, null, Instant.parse("2026-01-15T10:15:30Z")));

        mockMvc.perform(get(BASE + "/" + id + "/status").with(authenticatedJwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paymentId").value(id.toString()))
                .andExpect(jsonPath("$.status").value("COMPLETED"));
    }

    @Test
    void updatePaymentStatus_returns200() throws Exception {
        UUID id = UUID.randomUUID();
        when(paymentService.updateStatus(eq(id), any())).thenReturn(sample(id, PaymentStatus.COMPLETED));

        mockMvc.perform(patch(BASE + "/" + id + "/status").with(authenticatedJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"COMPLETED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));
    }

    @Test
    void updatePaymentStatus_returns409ForInvalidTransition() throws Exception {
        UUID id = UUID.randomUUID();
        when(paymentService.updateStatus(eq(id), any()))
                .thenThrow(new InvalidStatusTransitionException(PaymentStatus.COMPLETED, PaymentStatus.FAILED));

        mockMvc.perform(patch(BASE + "/" + id + "/status").with(authenticatedJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"FAILED\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value("Cannot change payment status from COMPLETED to FAILED"));
    }

    @Test
    void updatePaymentStatus_returns400WhenStatusMissingOrUnknown() throws Exception {
        UUID id = UUID.randomUUID();

        mockMvc.perform(patch(BASE + "/" + id + "/status").with(authenticatedJwt())
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.violations[?(@.field=='status')]").exists());

        mockMvc.perform(patch(BASE + "/" + id + "/status").with(authenticatedJwt())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"BOGUS\"}"))
                .andExpect(status().isBadRequest());
    }

    // ---------- history ----------

    @Test
    void listPayments_returnsPagedResponseWithDefaults() throws Exception {
        UUID id = UUID.randomUUID();
        when(paymentService.listPayments(null, 0, 20)).thenReturn(
                new PageResponse<>(List.of(sample(id, PaymentStatus.PENDING)), 0, 20, 1, 1, true, true));

        mockMvc.perform(get(BASE).with(authenticatedJwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].paymentId").value(id.toString()))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.totalPages").value(1));
    }

    @Test
    void listPayments_passesStatusAndPagingParameters() throws Exception {
        when(paymentService.listPayments(PaymentStatus.FAILED, 2, 5)).thenReturn(
                new PageResponse<>(List.of(), 2, 5, 11, 3, false, true));

        mockMvc.perform(get(BASE).with(authenticatedJwt()).param("status", "FAILED").param("page", "2").param("size", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(2))
                .andExpect(jsonPath("$.totalPages").value(3));
    }

    @Test
    void listPayments_returns400WhenSizeTooLarge() throws Exception {
        mockMvc.perform(get(BASE).with(authenticatedJwt()).param("size", "1000"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.violations[?(@.field=='size')]").exists());
        verifyNoInteractions(paymentService);
    }

    @Test
    void listPayments_returns400WhenPageNegative() throws Exception {
        mockMvc.perform(get(BASE).with(authenticatedJwt()).param("page", "-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.violations[?(@.field=='page')]").exists());
    }

    @Test
    void listPayments_returns400ForUnknownStatusFilter() throws Exception {
        mockMvc.perform(get(BASE).with(authenticatedJwt()).param("status", "BOGUS"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid value for parameter 'status'"));
    }

    @Test
    void unsupportedMethod_returns405InCommonErrorFormat() throws Exception {
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .delete(BASE + "/" + UUID.randomUUID()).with(authenticatedJwt()))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.status").value(405))
                .andExpect(jsonPath("$.error").value("Method Not Allowed"));
    }
}
