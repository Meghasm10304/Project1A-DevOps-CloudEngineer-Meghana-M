package com.novapay.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import org.springframework.http.HttpStatus;

import java.time.Instant;
import java.util.List;

/**
 * The single error format returned by every endpoint.
 */
public record ApiErrorResponse(
        Instant timestamp,
        int status,
        String error,
        String message,
        String path,
        @JsonInclude(JsonInclude.Include.NON_EMPTY) List<FieldViolation> violations
) {

    public record FieldViolation(String field, String message) {
    }

    public static ApiErrorResponse of(HttpStatus status, String message, String path) {
        return of(status, message, path, List.of());
    }

    public static ApiErrorResponse of(HttpStatus status, String message, String path,
                                      List<FieldViolation> violations) {
        return new ApiErrorResponse(Instant.now(), status.value(), status.getReasonPhrase(),
                message, path, violations);
    }
}
