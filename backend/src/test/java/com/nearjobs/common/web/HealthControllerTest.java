package com.nearjobs.common.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Verifies the public {@code /api/v1/health} endpoint returns expected payload
 * and is reachable without authentication.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class HealthControllerTest {

    @Autowired MockMvc mvc;

    @Test
    void returnsUpStatusWithMetadata() throws Exception {
        mvc.perform(get("/api/v1/health"))
                .andExpect(status().isOk())
                .andExpect(header().exists("X-Request-Id"))
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.name").value("nearjobs-backend"))
                .andExpect(jsonPath("$.apiBasePath").value("/api/v1"))
                .andExpect(jsonPath("$.capabilities.otp").value(true))
                .andExpect(jsonPath("$.capabilities.geosearch").value(true));
    }

    @Test
    void propagatesIncomingRequestId() throws Exception {
        mvc.perform(get("/api/v1/health").header("X-Request-Id", "trace-12345"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Request-Id", "trace-12345"));
    }
}
