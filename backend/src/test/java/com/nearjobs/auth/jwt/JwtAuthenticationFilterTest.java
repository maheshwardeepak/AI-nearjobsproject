package com.nearjobs.auth.jwt;

import com.nearjobs.support.AbstractIntegrationTest;
import com.nearjobs.user.domain.User;
import com.nearjobs.user.domain.UserRole;
import com.nearjobs.user.domain.UserStatus;
import com.nearjobs.user.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@AutoConfigureMockMvc
class JwtAuthenticationFilterTest extends AbstractIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired JwtService jwt;
    @Autowired UserRepository users;

    private User user;

    @BeforeEach
    void seed() {
        final User u = new User();
        u.setPhone("+919900099999");
        u.setRole(UserRole.JOBSEEKER);
        u.setStatus(UserStatus.ACTIVE);
        u.setFullName("Filter Test");
        user = users.save(u);
    }

    @AfterEach
    void cleanup() { users.deleteById(user.getId()); }

    @Test
    void validBearerTokenAuthenticatesProtectedRoute() throws Exception {
        final String token = jwt.issueAccessToken(user);
        mvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(user.getId().toString()));
    }

    @Test
    void missingTokenIsRejectedWithProblemJson() throws Exception {
        mvc.perform(get("/api/v1/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("unauthorized"))
                .andExpect(jsonPath("$.title").value("Unauthorized"));
    }

    @Test
    void malformedBearerTokenIsTreatedAsAnonymous() throws Exception {
        mvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer not.a.real.jwt"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void publicHealthEndpointDoesNotRequireToken() throws Exception {
        mvc.perform(get("/api/v1/health"))
                .andExpect(status().isOk());
    }
}
