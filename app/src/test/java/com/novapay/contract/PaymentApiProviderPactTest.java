
package com.novapay.contract;

import au.com.dius.pact.provider.junit5.HttpTestTarget;
import au.com.dius.pact.provider.junit5.PactVerificationContext;
import au.com.dius.pact.provider.junit5.PactVerificationInvocationContextProvider;
import au.com.dius.pact.provider.junitsupport.Provider;
import au.com.dius.pact.provider.junitsupport.State;
import au.com.dius.pact.provider.junitsupport.loader.PactFolder;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.junit.jupiter.api.TestTemplate;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;

@Provider("NovaPayPaymentsApi")
@PactFolder("pacts")
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "DB_USERNAME=unused-in-tests",
                "DB_PASSWORD=unused-in-tests"
        }
)
@Testcontainers(disabledWithoutDocker = true)
class PaymentApiProviderPactTest {

    @LocalServerPort
    private int port;

    // Test-only decoder: Pact verification does not contact Keycloak.
    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres =
            new PostgreSQLContainer("postgres:16-alpine");

    @BeforeEach
    void configureProvider(PactVerificationContext context) {
        when(jwtDecoder.decode(anyString())).thenReturn(
                Jwt.withTokenValue("test-token")
                        .header("alg", "none")
                        .claim("sub", "pact-test")
                        .build()
        );
        context.setTarget(new HttpTestTarget("localhost", port));
    }

    @State("payment creation is available")
    void paymentCreationIsAvailable() {
        // No pre-existing payment is required for payment creation.
        // The provider uses the Testcontainers PostgreSQL database.
    }

    @TestTemplate
    @ExtendWith(PactVerificationInvocationContextProvider.class)
    void verifyPact(PactVerificationContext context) {
        context.verifyInteraction();
    }
}
