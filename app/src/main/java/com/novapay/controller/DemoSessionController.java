package com.novapay.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.ResponseEntity;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Demonstrates shared HTTP session state backed by Redis.
 * Contains no authentication or sensitive payment information.
 */
@RestController
@RequestMapping("/api/v1/demo-session")
public class DemoSessionController {

    private static final String SESSION_ID = "demoSessionId";
    private static final String CREATED_AT = "createdAt";

    @GetMapping("/csrf")
    public Map<String, String> getCsrfToken(CsrfToken csrfToken) {
        return Map.of(
                "token", csrfToken.getToken(),
                "headerName", csrfToken.getHeaderName()
        );
    }

    @PostMapping
    public ResponseEntity<Map<String, String>> createSession(
            HttpSession session) {

        String demoId = UUID.randomUUID().toString();
        String createdAt = Instant.now().toString();

        session.setAttribute(SESSION_ID, demoId);
        session.setAttribute(CREATED_AT, createdAt);

        return ResponseEntity.ok(Map.of(
                "sessionId", demoId,
                "createdAt", createdAt,
                "message", "Demo session created"
        ));
    }

    @GetMapping
    public ResponseEntity<Map<String, String>> getSession(
            HttpServletRequest request) {

        HttpSession session = request.getSession(false);

        if (session == null || session.getAttribute(SESSION_ID) == null) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(Map.of(
                "sessionId", session.getAttribute(SESSION_ID).toString(),
                "createdAt", session.getAttribute(CREATED_AT).toString(),
                "message", "Demo session retrieved"
        ));
    }

    @DeleteMapping
    public ResponseEntity<Void> invalidateSession(
            HttpServletRequest request) {

        HttpSession session = request.getSession(false);

        if (session != null) {
            session.invalidate();
        }

        return ResponseEntity.noContent().build();
    }
}
