package com.nearjobs.user.web;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nearjobs.auth.jwt.JwtService;
import com.nearjobs.support.AbstractIntegrationTest;
import com.nearjobs.user.domain.EmployerProfile;
import com.nearjobs.user.domain.JobseekerProfile;
import com.nearjobs.user.domain.User;
import com.nearjobs.user.domain.UserRole;
import com.nearjobs.user.domain.UserStatus;
import com.nearjobs.user.repository.EmployerProfileRepository;
import com.nearjobs.user.repository.JobseekerProfileRepository;
import com.nearjobs.user.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * End-to-end profile CRUD test. Seeds a jobseeker and an employer directly,
 * issues JWTs, and walks the full HTTP API.
 */
@AutoConfigureMockMvc
class UserProfileApiTest extends AbstractIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired JwtService jwt;
    @Autowired UserRepository users;
    @Autowired JobseekerProfileRepository jobseekerProfiles;
    @Autowired EmployerProfileRepository employerProfiles;

    private User seeker;
    private User employer;
    private String seekerToken;
    private String employerToken;

    @BeforeEach
    void seed() {
        seeker = persistUser(UserRole.JOBSEEKER, "+91990000" + slot(1), "alice+" + slot(1) + "@nj.test", "Alice");
        employer = persistUser(UserRole.EMPLOYER, "+91990000" + slot(2), "bob+" + slot(2) + "@nj.test", "Bob");

        // Auto-create profile shells (mirrors AuthService behaviour).
        final JobseekerProfile js = new JobseekerProfile();
        js.setUser(seeker);
        jobseekerProfiles.save(js);

        final EmployerProfile e = new EmployerProfile();
        e.setUser(employer);
        e.setCompanyName("Initial Co");
        employerProfiles.save(e);

        seekerToken = jwt.issueAccessToken(seeker);
        employerToken = jwt.issueAccessToken(employer);
    }

    @AfterEach
    void cleanup() {
        users.deleteById(seeker.getId());
        users.deleteById(employer.getId());
    }

    @Test
    void getMeReturnsTheAuthenticatedAccount() throws Exception {
        mvc.perform(get("/api/v1/users/me").header("Authorization", "Bearer " + seekerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(seeker.getId().toString()))
                .andExpect(jsonPath("$.role").value("JOBSEEKER"));
    }

    @Test
    void patchMeUpdatesNameAndLocale() throws Exception {
        mvc.perform(patch("/api/v1/users/me")
                        .header("Authorization", "Bearer " + seekerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"Alice Iyer","locale":"hi"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Alice Iyer"))
                .andExpect(jsonPath("$.locale").value("hi"));
    }

    @Test
    void patchMeRejectsDuplicateEmail() throws Exception {
        mvc.perform(patch("/api/v1/users/me")
                        .header("Authorization", "Bearer " + seekerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s"}
                                """.formatted(employer.getEmail())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("conflict"));
    }

    @Test
    void publicByIdRedactsPhoneAndEmail() throws Exception {
        mvc.perform(get("/api/v1/users/" + seeker.getId())
                        .header("Authorization", "Bearer " + employerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(seeker.getId().toString()))
                .andExpect(jsonPath("$.phone").doesNotExist())
                .andExpect(jsonPath("$.email").doesNotExist())
                .andExpect(jsonPath("$.fullName").value("Alice"));
    }

    @Test
    void jobseekerProfileGetThenPutThenGetRoundTrips() throws Exception {
        // Initial GET — empty shell.
        mvc.perform(get("/api/v1/jobseekers/me/profile")
                        .header("Authorization", "Bearer " + seekerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(seeker.getId().toString()));

        // PUT with a real payload.
        mvc.perform(put("/api/v1/jobseekers/me/profile")
                        .header("Authorization", "Bearer " + seekerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "headline":"Senior React engineer",
                                  "bio":"5+ years building production SPAs.",
                                  "skills":["React"," typescript ","REACT","node"],
                                  "experienceYears":5,
                                  "currentLocation":{"latitude":19.076,"longitude":72.8777},
                                  "city":"Mumbai",
                                  "state":"MH",
                                  "country":"IN",
                                  "preferredRadiusKm":15,
                                  "preferredJobTypes":["FULL_TIME","CONTRACT"],
                                  "expectedSalaryMin":50000,
                                  "expectedSalaryMax":80000,
                                  "availability":"WITHIN_15_DAYS",
                                  "languages":["en","hi"]
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.headline").value("Senior React engineer"))
                .andExpect(jsonPath("$.skills").value(org.hamcrest.Matchers.containsInAnyOrder("react", "typescript", "node")))
                .andExpect(jsonPath("$.preferredRadiusKm").value(15))
                .andExpect(jsonPath("$.expectedSalaryMin").value(50000))
                .andExpect(jsonPath("$.expectedSalaryMax").value(80000))
                .andExpect(jsonPath("$.currentLocation.latitude").value(19.076));

        // Final GET — values are persisted.
        final var json2 = mvc.perform(get("/api/v1/jobseekers/me/profile")
                        .header("Authorization", "Bearer " + seekerToken))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        final JsonNode tree = json.readTree(json2);
        assertThat(tree.get("availability").asText()).isEqualTo("WITHIN_15_DAYS");
        assertThat(tree.get("city").asText()).isEqualTo("Mumbai");
    }

    @Test
    void jobseekerProfileRejectsInvertedSalaryRange() throws Exception {
        mvc.perform(put("/api/v1/jobseekers/me/profile")
                        .header("Authorization", "Bearer " + seekerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"expectedSalaryMin":80000, "expectedSalaryMax":50000}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("bad_request"));
    }

    @Test
    void jobseekerEndpointForbidsEmployers() throws Exception {
        mvc.perform(get("/api/v1/jobseekers/me/profile")
                        .header("Authorization", "Bearer " + employerToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void employerProfileUpsertAndPublicLookup() throws Exception {
        // Upsert
        mvc.perform(put("/api/v1/employers/me/profile")
                        .header("Authorization", "Bearer " + employerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "companyName":"NearJobs Test Co",
                                  "industry":"SaaS",
                                  "companySize":"SMALL",
                                  "website":"https://nearjobs.test",
                                  "description":"We build hiring tech.",
                                  "primaryLocation":{"latitude":19.076,"longitude":72.8777},
                                  "city":"Mumbai"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.companyName").value("NearJobs Test Co"))
                .andExpect(jsonPath("$.companySize").value("SMALL"));

        // Resolve the employer profile id.
        final var meBody = mvc.perform(get("/api/v1/employers/me/profile")
                        .header("Authorization", "Bearer " + employerToken))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        final UUID profileId = UUID.fromString(json.readTree(meBody).get("id").asText());

        // Public lookup (any authenticated principal can call it).
        mvc.perform(get("/api/v1/employers/" + profileId)
                        .header("Authorization", "Bearer " + seekerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.companyName").value("NearJobs Test Co"));
    }

    @Test
    void employerEndpointForbidsJobseekersFromEditing() throws Exception {
        mvc.perform(put("/api/v1/employers/me/profile")
                        .header("Authorization", "Bearer " + seekerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"companyName":"Hijack Inc"}
                                """))
                .andExpect(status().isForbidden());
    }

    // ============== helpers ==============
    private User persistUser(final UserRole role, final String phone, final String email, final String name) {
        final User u = new User();
        u.setPhone(phone);
        u.setEmail(email);
        u.setRole(role);
        u.setStatus(UserStatus.ACTIVE);
        u.setFullName(name);
        u.setNotificationPrefs(User.defaultNotificationPrefs());
        return users.save(u);
    }

    private static String slot(final int n) {
        // Combine nano-time + slot id to keep phone unique across parallel test runs.
        final long base = System.nanoTime() % 100_000;
        return String.format("%05d%d", base, n);
    }
}
