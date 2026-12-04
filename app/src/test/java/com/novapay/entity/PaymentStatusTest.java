package com.novapay.entity;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

class PaymentStatusTest {

    @ParameterizedTest(name = "{0} -> {1} allowed = {2}")
    @CsvSource({
            "PENDING,   COMPLETED, true",
            "PENDING,   FAILED,    true",
            "PENDING,   PENDING,   false",
            "COMPLETED, PENDING,   false",
            "COMPLETED, FAILED,    false",
            "COMPLETED, COMPLETED, false",
            "FAILED,    PENDING,   false",
            "FAILED,    COMPLETED, false",
            "FAILED,    FAILED,    false"
    })
    void canTransitionTo_followsLifecycleRules(PaymentStatus from, PaymentStatus to, boolean allowed) {
        assertThat(from.canTransitionTo(to)).isEqualTo(allowed);
    }
}
