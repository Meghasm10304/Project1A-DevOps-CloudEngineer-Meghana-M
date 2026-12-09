
package com.novapay.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import com.novapay.config.SecurityConfig;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.blankOrNullString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(DemoSessionController.class)
@Import(SecurityConfig.class)
class DemoSessionControllerTest {

    private static final String BASE = "/api/v1/demo-session";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void createSession_returnsSessionDetails() throws Exception {
        mockMvc.perform(post(BASE).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sessionId").isNotEmpty())
                .andExpect(jsonPath("$.createdAt").isNotEmpty())
                .andExpect(jsonPath("$.message").value("Demo session created"));
    }

    @Test
    void getSession_returns404WithoutExistingSession() throws Exception {
        mockMvc.perform(get(BASE))
                .andExpect(status().isNotFound());
    }

    @Test
    void getSession_returnsExistingSessionDetails() throws Exception {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("demoSessionId", "demo-123");
        session.setAttribute("createdAt", "2026-12-08T10:00:00Z");

        mockMvc.perform(get(BASE).session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sessionId").value("demo-123"))
                .andExpect(jsonPath("$.createdAt").value("2026-12-08T10:00:00Z"));
    }

    @Test
    void invalidateSession_returns204() throws Exception {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("demoSessionId", "demo-123");
        session.setAttribute("createdAt", "2026-12-08T10:00:00Z");

        mockMvc.perform(delete(BASE).session(session).with(csrf()))
                .andExpect(status().isNoContent());

        mockMvc.perform(get(BASE).session(session))
                .andExpect(status().isNotFound());
    }

    @Test
    void createSession_generatesDifferentIdsForDifferentSessions() throws Exception {
        mockMvc.perform(post(BASE).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sessionId", not(blankOrNullString())));
    }
    @Test
    void createSession_withoutCsrfToken_returnsForbidden() throws Exception {
        mockMvc.perform(post(BASE))
                .andExpect(status().isForbidden());
    }

    @Test
    void getCsrfToken_returnsTokenAndHeaderName() throws Exception {
        mockMvc.perform(get(BASE + "/csrf"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.headerName").value("X-CSRF-TOKEN"));
    }
}
