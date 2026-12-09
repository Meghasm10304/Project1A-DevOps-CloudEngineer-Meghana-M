
package com.novapay.contract;

import au.com.dius.pact.consumer.MockServer;
import au.com.dius.pact.consumer.dsl.PactDslJsonBody;
import au.com.dius.pact.consumer.dsl.PactDslWithProvider;
import au.com.dius.pact.consumer.junit5.PactConsumerTest;
import au.com.dius.pact.consumer.junit5.PactTestFor;
import au.com.dius.pact.core.model.PactSpecVersion;
import au.com.dius.pact.core.model.V4Pact;
import au.com.dius.pact.core.model.annotations.Pact;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@PactConsumerTest
class PaymentApiConsumerPactTest {

    private static final String PROVIDER = "NovaPayPaymentsApi";
    private static final String CONSUMER = "NovaPayPaymentsConsumer";

    @Pact(provider = PROVIDER, consumer = CONSUMER)
    public V4Pact createPaymentContract(PactDslWithProvider builder) {

        PactDslJsonBody responseBody = new PactDslJsonBody()
                .uuid("paymentId")
                .stringValue("senderAccount", "1234567890")
                .stringValue("receiverAccount", "9876543210")
                .numberType("amount", 125.50)
                .stringValue("currency", "INR")
                .stringValue("status", "PENDING")
                .stringMatcher(
                        "createdAt",
                        "\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}(\\.\\d+)?Z",
                        "2026-12-07T21:33:52.123Z"
                )
                .stringMatcher(
                        "updatedAt",
                        "\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}(\\.\\d+)?Z",
                        "2026-12-07T21:33:52.123Z"
                );

        return builder
                .given("payment creation is available")
                .uponReceiving("a valid request to create a payment")
                .path("/api/v1/payments")
                .method("POST")
                .headers(Map.of(
                        "Content-Type", "application/json",
                        "Authorization", "Bearer test-token"))
                .body("""
                        {
                          "senderAccount": "1234567890",
                          "receiverAccount": "9876543210",
                          "amount": 125.50,
                          "currency": "INR"
                        }
                        """)
                .willRespondWith()
                .status(201)
                .headers(Map.of("Content-Type", "application/json"))
                .body(responseBody)
                .toPact(V4Pact.class);
    }

    @Test
    @PactTestFor(
            providerName = PROVIDER,
            pactVersion = PactSpecVersion.V4
    )
    void consumerCanCreatePayment(MockServer mockServer) throws Exception {

        String requestBody = """
                {
                  "senderAccount": "1234567890",
                  "receiverAccount": "9876543210",
                  "amount": 125.50,
                  "currency": "INR"
                }
                """;

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(mockServer.getUrl() + "/api/v1/payments"))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer test-token")
                .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                .build();

        HttpResponse<String> response = HttpClient.newHttpClient()
                .send(request, HttpResponse.BodyHandlers.ofString());

        assertEquals(201, response.statusCode());

        JsonNode json = new ObjectMapper().readTree(response.body());

        assertTrue(json.get("paymentId").asText().matches(
                "[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}"
        ));

        assertEquals("1234567890", json.get("senderAccount").asText());
        assertEquals("9876543210", json.get("receiverAccount").asText());
        assertEquals(125.50, json.get("amount").asDouble(), 0.001);
        assertEquals("INR", json.get("currency").asText());
        assertEquals("PENDING", json.get("status").asText());
    }
}
