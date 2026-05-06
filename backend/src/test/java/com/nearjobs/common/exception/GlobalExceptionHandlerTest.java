package com.nearjobs.common.exception;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.*;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Exercises {@link GlobalExceptionHandler} via a tiny test-only controller so
 * we can assert that domain exceptions become RFC-7807 problem+json envelopes.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class GlobalExceptionHandlerTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    @Test
    void notFoundExceptionMapsTo404Problem() throws Exception {
        mvc.perform(get("/__test__/notfound"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("not_found"))
                .andExpect(jsonPath("$.title").value("Not Found"))
                .andExpect(jsonPath("$.detail").value("user 42 missing"));
    }

    @Test
    void conflictExceptionMapsTo409Problem() throws Exception {
        mvc.perform(post("/__test__/conflict"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("conflict"));
    }

    @Test
    void rateLimitExceptionMapsTo429Problem() throws Exception {
        mvc.perform(post("/__test__/ratelimited"))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("rate_limit_exceeded"));
    }

    @TestConfiguration
    static class TestControllers {
        @Bean TestThrowingController controller() { return new TestThrowingController(); }
    }

    @RestController
    @RequestMapping("/__test__")
    static class TestThrowingController {
        @GetMapping("/notfound")    void nf()     { throw new NotFoundException("user 42 missing"); }
        @PostMapping("/conflict")   void c()      { throw new ConflictException("duplicate"); }
        @PostMapping("/ratelimited")void rl()     { throw new RateLimitExceededException("slow down"); }
    }
}
