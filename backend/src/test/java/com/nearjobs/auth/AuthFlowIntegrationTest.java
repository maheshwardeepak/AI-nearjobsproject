package com.nearjobs.auth;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nearjobs.auth.sms.MockSmsSender;
import com.nearjobs.auth.sms.SmsSender;
import com.nearjobs.support.AbstractIntegrationTest;
import com.nearjobs.user.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Black-box integration test for the auth flow. Spins the full Spring context
 * with PostGIS + Redis containers, registers a deterministic in-memory SMS
 * sender as the only {@link SmsSender}, then exercises:
 *
 * <ol>
 *   <li>request OTP for REGISTER</li>
 *   <li>read the code from {@link MockSmsSender}</li>
 *   <li>verify OTP → tokens issued, user persisted</li>
 *   <li>call /auth/me with the access token</li>
 *   <li>refresh tokens — old refresh becomes invalid (rotation)</li>
 *   <li>logout — refresh token revoked</li>
 * </ol>
 */
@AutoConfigureMockMvc
class AuthFlowIntegrationTest extends AbstractIntegrationTest {

    @TestConfiguration
    static class TestSms {
        @Bean
        @Primary
        MockSmsSender mockSmsSender() { return new MockSmsSender(); }
    }

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired MockSmsSender sms;
    @Autowired UserRepository users;

    private static final String PHONE = "+919900000444";

    @BeforeEach
    void clearSms() { sms.clear(); }

    @AfterEach
    void cleanUser() { users.findByPhone(PHONE).ifPresent(users::delete); }

    @Test
    void fullOtpRegisterFlowIssuesTokensAndAuthorisesMe() throws Exception {
        // 1. Request OTP
        mvc.perform(post("/api/v1/auth/otp/request")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"phone":"%s","purpose":"REGISTER"}
                                """.formatted(PHONE)))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.data.expiresInSeconds").isNumber())
                .andExpect(jsonPath("$.data.target").value("*".repeat(PHONE.length() - 2) + PHONE.substring(PHONE.length() - 2)));

        final String code = extractCode(sms.lastFor(PHONE).body());
        assertThat(code).matches("\\d{6}");

        // 2. Verify OTP — tokens issued, user persisted
        final MvcResult verifyResult = mvc.perform(post("/api/v1/auth/otp/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"phone":"%s","code":"%s","purpose":"REGISTER"}
                                """.formatted(PHONE, code)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.refreshToken").isNotEmpty())
                .andExpect(jsonPath("$.user.phone").value(PHONE))
                .andReturn();

        final JsonNode body = json.readTree(verifyResult.getResponse().getContentAsString());
        final String access  = body.get("accessToken").asText();
        final String refresh = body.get("refreshToken").asText();

        assertThat(users.findByPhone(PHONE)).isPresent();
        assertThat(users.findByPhone(PHONE).get().isPhoneVerified()).isTrue();

        // 3. /auth/me with the access token
        mvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + access))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.phone").value(PHONE));

        // /auth/me without token → 401
        mvc.perform(get("/api/v1/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("unauthorized"));

        // 4. Refresh — issues a new pair, old refresh becomes invalid
        final MvcResult refreshResult = mvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"refreshToken":"%s"}
                                """.formatted(refresh)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.refreshToken").isNotEmpty())
                .andReturn();

        final String newRefresh = json.readTree(refreshResult.getResponse().getContentAsString())
                .get("refreshToken").asText();
        assertThat(newRefresh).isNotEqualTo(refresh);

        // Old refresh now revoked → 401
        mvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"refreshToken":"%s"}
                                """.formatted(refresh)))
                .andExpect(status().isUnauthorized());

        // 5. Logout — new refresh becomes invalid too
        mvc.perform(post("/api/v1/auth/logout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"refreshToken":"%s"}
                                """.formatted(newRefresh)))
                .andExpect(status().isOk());

        mvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"refreshToken":"%s"}
                                """.formatted(newRefresh)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void registerEndpointEnforcesUniquePhone() throws Exception {
        // First register succeeds
        mvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"phone":"%s","fullName":"Alice","role":"JOBSEEKER"}
                                """.formatted(PHONE)))
                .andExpect(status().isCreated());

        // Duplicate → 409
        mvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"phone":"%s","fullName":"Bob","role":"JOBSEEKER"}
                                """.formatted(PHONE)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("conflict"));
    }

    @Test
    void registerRejectsAdminRoleSelfSignup() throws Exception {
        mvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"phone":"%s","fullName":"Eve","role":"ADMIN"}
                                """.formatted(PHONE)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("bad_request"));
    }

    @Test
    void otpVerifyWithWrongCodeReturns401() throws Exception {
        mvc.perform(post("/api/v1/auth/otp/request")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"phone":"%s","purpose":"REGISTER"}
                                """.formatted(PHONE)))
                .andExpect(status().isAccepted());

        mvc.perform(post("/api/v1/auth/otp/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"phone":"%s","code":"000000","purpose":"REGISTER"}
                                """.formatted(PHONE)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void requestOtpForLoginWithUnknownAccountReturns404() throws Exception {
        mvc.perform(post("/api/v1/auth/otp/request")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"phone":"+919900088888","purpose":"LOGIN"}
                                """))
                .andExpect(status().isNotFound());
    }

    @Test
    void validationFailureReturnsProblemJson() throws Exception {
        mvc.perform(post("/api/v1/auth/otp/request")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"phone":"not-a-phone","purpose":"REGISTER"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("validation_failed"))
                .andExpect(jsonPath("$.errors").isArray());
    }

    private static String extractCode(final String body) {
        final Matcher m = Pattern.compile("(\\d{6})").matcher(body);
        if (!m.find()) throw new IllegalStateException("no 6-digit code found in: " + body);
        return m.group(1);
    }
}
