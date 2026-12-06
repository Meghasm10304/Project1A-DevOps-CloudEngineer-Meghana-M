package com.novapay.integration;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationVersion;
import org.junit.jupiter.api.Test;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers(disabledWithoutDocker = true)
class DatabaseMigrationIT {

    @Container
    static PostgreSQLContainer postgres =
            new PostgreSQLContainer("postgres:16-alpine");

    @Test
    void expandMigration_backfillsExistingFailureReasons() throws Exception {
        // First, create the database using only the V1 and V2 schema.
        Flyway.configure()
                .dataSource(
                        postgres.getJdbcUrl(),
                        postgres.getUsername(),
                        postgres.getPassword())
                .locations("classpath:db/migration")
                .target(MigrationVersion.fromVersion("2"))
                .load()
                .migrate();

        UUID paymentId = UUID.randomUUID();
        String originalFailure = "Legacy payment failure before V3";

        // Insert a record using the old V2 column.
        try (Connection connection = DriverManager.getConnection(
                    postgres.getJdbcUrl(),
                    postgres.getUsername(),
                    postgres.getPassword());
             PreparedStatement statement = connection.prepareStatement("""
                    INSERT INTO payments (
                        id, sender_account, receiver_account, amount,
                        currency, status, created_at, updated_at,
                        version, failure_reason
                    )
                    VALUES (
                        ?, 'ACC100001', 'ACC200002', 25.00,
                        'USD', 'FAILED', CURRENT_TIMESTAMP,
                        CURRENT_TIMESTAMP, 0, ?
                    )
                    """)) {

            statement.setObject(1, paymentId);
            statement.setString(2, originalFailure);
            statement.executeUpdate();
        }

        // Now apply the complete migration sequence, including V3.
        Flyway.configure()
                .dataSource(
                        postgres.getJdbcUrl(),
                        postgres.getUsername(),
                        postgres.getPassword())
                .locations("classpath:db/migration")
                .load()
                .migrate();

        // Verify that V3 backfilled the new column without losing old data.
        try (Connection connection = DriverManager.getConnection(
                    postgres.getJdbcUrl(),
                    postgres.getUsername(),
                    postgres.getPassword());
             PreparedStatement statement = connection.prepareStatement("""
                    SELECT failure_reason, failure_details
                    FROM payments
                    WHERE id = ?
                    """)) {

            statement.setObject(1, paymentId);

            try (ResultSet result = statement.executeQuery()) {
                assertThat(result.next()).isTrue();
                assertThat(result.getString("failure_reason"))
                        .isEqualTo(originalFailure);
                assertThat(result.getString("failure_details"))
                        .isEqualTo(originalFailure);
                assertThat(result.next()).isFalse();
            }
        }
    }
}
