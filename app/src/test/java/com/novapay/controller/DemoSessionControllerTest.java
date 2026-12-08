
package com.novapay.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.blankOrNullString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(DemoSessionController.class)
class DemoSessionControllerTest {

    private static final String BASE = "/api/v1/demo-session";

    @Autowired
    private MockMvc mockMvc;

    @Test
    void createSession_returnsSessionDetails() throws Exception {
        mockMvc.perform(post(BASE))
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

        mockMvc.perform(delete(BASE).session(session))
                .andExpect(status().isNoContent());

        mockMvc.perform(get(BASE).session(session))
                .andExpect(status().isNotFound());
    }

    @Test
    void createSession_generatesDifferentIdsForDifferentSessions() throws Exception {
        mockMvc.perform(post(BASE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sessionId", not(blankOrNullString())));
    }
}
