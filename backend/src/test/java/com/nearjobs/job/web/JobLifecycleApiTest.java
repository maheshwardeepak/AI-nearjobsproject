package com.nearjobs.job.web;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nearjobs.auth.jwt.JwtService;
import com.nearjobs.common.geo.GeoUtils;
import com.nearjobs.job.domain.Job;
import com.nearjobs.job.domain.JobStatus;
import com.nearjobs.job.domain.JobType;
import com.nearjobs.job.domain.WorkMode;
import com.nearjobs.job.repository.JobRepository;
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
import org.springframework.test.web.servlet.MvcResult;

import java.time.OffsetDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * End-to-end test for the job lifecycle API. Covers:
 * <ul>
 *   <li>create → DRAFT</li>
 *   <li>update while DRAFT</li>
 *   <li>publish (verified employer → ACTIVE) including slug visibility on /by-slug</li>
 *   <li>publish (unverified employer → PENDING_REVIEW)</li>
 *   <li>2-active rule enforcement on the third publish for unverified</li>
 *   <li>pause / resume / close transitions</li>
 *   <li>view-count increment via /by-slug</li>
 *   <li>distance attached on /jobs/{id} for jobseekers, omitted for employers</li>
 *   <li>ownership 403 (other employer cannot edit)</li>
 *   <li>edit blocked once ACTIVE</li>
 * </ul>
 */
@AutoConfigureMockMvc
class JobLifecycleApiTest extends AbstractIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired JwtService jwt;
    @Autowired UserRepository users;
    @Autowired EmployerProfileRepository employers;
    @Autowired JobseekerProfileRepository seekers;
    @Autowired JobRepository jobs;

    private User verifiedEmployerUser;
    private User unverifiedEmployerUser;
    private User otherEmployerUser;
    private User seekerUser;

    private EmployerProfile verifiedEmployer;
    private EmployerProfile unverifiedEmployer;
    private EmployerProfile otherEmployer;
    private JobseekerProfile seekerProfile;

    private String verifiedToken;
    private String unverifiedToken;
    private String otherEmployerToken;
    private String seekerToken;

    @BeforeEach
    void seed() {
        verifiedEmployerUser   = persistUser(UserRole.EMPLOYER, "v",  "Verified Co");
        unverifiedEmployerUser = persistUser(UserRole.EMPLOYER, "u",  "Unverified Co");
        otherEmployerUser      = persistUser(UserRole.EMPLOYER, "o",  "Other Co");
        seekerUser             = persistUser(UserRole.JOBSEEKER, "s", "Seeker");

        verifiedEmployer   = persistEmployer(verifiedEmployerUser,   "Verified Co",   true);
        unverifiedEmployer = persistEmployer(unverifiedEmployerUser, "Unverified Co", false);
        otherEmployer      = persistEmployer(otherEmployerUser,      "Other Co",      true);
        seekerProfile      = persistSeeker(seekerUser);

        verifiedToken      = jwt.issueAccessToken(verifiedEmployerUser);
        unverifiedToken    = jwt.issueAccessToken(unverifiedEmployerUser);
        otherEmployerToken = jwt.issueAccessToken(otherEmployerUser);
        seekerToken        = jwt.issueAccessToken(seekerUser);
    }

    @AfterEach
    void cleanup() {
        jobs.deleteAll();
        // employers / users cleaned via cascade through users delete:
        users.deleteAll(java.util.List.of(
                verifiedEmployerUser, unverifiedEmployerUser, otherEmployerUser, seekerUser));
    }

    @Test
    void createUpdatePublishVerifiedEmployerAndPublicSlugReadIncrementsViews() throws Exception {
        // 1. Create
        final MvcResult created = mvc.perform(post("/api/v1/jobs")
                        .header("Authorization", "Bearer " + verifiedToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jobBody("Senior Backend Engineer", 19.076, 72.8777)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.slug").exists())
                .andReturn();
        final JsonNode createdJson = json.readTree(created.getResponse().getContentAsString());
        final UUID jobId = UUID.fromString(createdJson.get("id").asText());
        final String slug = createdJson.get("slug").asText();

        // 2. Update while DRAFT
        mvc.perform(put("/api/v1/jobs/" + jobId)
                        .header("Authorization", "Bearer " + verifiedToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jobBody("Lead Backend Engineer", 19.076, 72.8777)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Lead Backend Engineer"));

        // 3. Publish — verified employer goes straight to ACTIVE
        mvc.perform(post("/api/v1/jobs/" + jobId + "/publish")
                        .header("Authorization", "Bearer " + verifiedToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.publishedAt").exists());

        // 4. Public slug read — anonymous, no token
        final long beforeViews = jobs.findById(jobId).orElseThrow().getViewCount();
        mvc.perform(get("/api/v1/jobs/" + slug + "/by-slug"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Lead Backend Engineer"))
                .andExpect(jsonPath("$.status").value("ACTIVE"));
        final long afterViews = jobs.findById(jobId).orElseThrow().getViewCount();
        assertThat(afterViews).isGreaterThan(beforeViews);

        // 5. Edit blocked once ACTIVE
        mvc.perform(put("/api/v1/jobs/" + jobId)
                        .header("Authorization", "Bearer " + verifiedToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jobBody("Should Fail", 19.076, 72.8777)))
                .andExpect(status().isConflict());
    }

    @Test
    void unverifiedEmployerPublishGoesToPendingReview() throws Exception {
        final UUID jobId = createDraft(unverifiedToken, "First Job");
        mvc.perform(post("/api/v1/jobs/" + jobId + "/publish")
                        .header("Authorization", "Bearer " + unverifiedToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING_REVIEW"));
    }

    @Test
    void twoActiveJobsRuleBlocksThirdActiveForUnverifiedEmployer() throws Exception {
        // Manually flip two jobs to ACTIVE for the unverified employer (admin path).
        persistActiveJob(unverifiedEmployer, "Active 1");
        persistActiveJob(unverifiedEmployer, "Active 2");

        // Third draft → publish → should land in PENDING_REVIEW (unverified path),
        // so the rule is checked when admin tries to force-publish too. Here we
        // exercise the rule via the resume path: make a paused job, try to
        // resume — should 409.
        final Job paused = persistJob(unverifiedEmployer, "Paused", JobStatus.PAUSED);

        mvc.perform(post("/api/v1/jobs/" + paused.getId() + "/resume")
                        .header("Authorization", "Bearer " + unverifiedToken))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("active jobs at once")));
    }

    @Test
    void verifiedEmployerHasNoActiveJobsLimit() throws Exception {
        for (int i = 0; i < 5; i++) persistActiveJob(verifiedEmployer, "Active " + i);
        // Pausing+resuming a sixth must still succeed
        final Job p = persistJob(verifiedEmployer, "Paused", JobStatus.PAUSED);
        mvc.perform(post("/api/v1/jobs/" + p.getId() + "/resume")
                        .header("Authorization", "Bearer " + verifiedToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    void pauseAndCloseTransitions() throws Exception {
        final UUID jobId = createDraft(verifiedToken, "Pause Me");
        mvc.perform(post("/api/v1/jobs/" + jobId + "/publish")
                        .header("Authorization", "Bearer " + verifiedToken))
                .andExpect(status().isOk());

        mvc.perform(post("/api/v1/jobs/" + jobId + "/pause")
                        .header("Authorization", "Bearer " + verifiedToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PAUSED"));

        // Pausing again is a 409 (only ACTIVE may be paused).
        mvc.perform(post("/api/v1/jobs/" + jobId + "/pause")
                        .header("Authorization", "Bearer " + verifiedToken))
                .andExpect(status().isConflict());

        mvc.perform(post("/api/v1/jobs/" + jobId + "/close")
                        .header("Authorization", "Bearer " + verifiedToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CLOSED"));

        // Cannot publish a CLOSED job.
        mvc.perform(post("/api/v1/jobs/" + jobId + "/publish")
                        .header("Authorization", "Bearer " + verifiedToken))
                .andExpect(status().isConflict());
    }

    @Test
    void otherEmployerCannotEditOrPublishMyJob() throws Exception {
        final UUID jobId = createDraft(verifiedToken, "My Job");

        mvc.perform(put("/api/v1/jobs/" + jobId)
                        .header("Authorization", "Bearer " + otherEmployerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jobBody("Hijack", 19.076, 72.8777)))
                .andExpect(status().isForbidden());

        mvc.perform(post("/api/v1/jobs/" + jobId + "/publish")
                        .header("Authorization", "Bearer " + otherEmployerToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void distanceMetersAttachedForJobseekerCallerOnlyWhenLocationStored() throws Exception {
        // Seeker has no location yet — distance is null.
        final Job active = persistActiveJob(verifiedEmployer, "Distance Test");
        mvc.perform(get("/api/v1/jobs/" + active.getId())
                        .header("Authorization", "Bearer " + seekerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.distanceMeters").doesNotExist());

        // Set seeker location → Mumbai. Job is also Mumbai (~0 km).
        seekerProfile.setCurrentLocation(GeoUtils.toPoint(19.076, 72.8777));
        seekers.save(seekerProfile);

        final MvcResult withDist = mvc.perform(get("/api/v1/jobs/" + active.getId())
                        .header("Authorization", "Bearer " + seekerToken))
                .andExpect(status().isOk())
                .andReturn();
        final JsonNode tree = json.readTree(withDist.getResponse().getContentAsString());
        assertThat(tree.has("distanceMeters")).isTrue();
        assertThat(tree.get("distanceMeters").asDouble()).isLessThan(1000.0); // < 1 km

        // Employer caller never gets distance.
        mvc.perform(get("/api/v1/jobs/" + active.getId())
                        .header("Authorization", "Bearer " + verifiedToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.distanceMeters").doesNotExist());
    }

    @Test
    void myJobsListReturnsPagedEnvelopeFilteredByStatus() throws Exception {
        persistActiveJob(verifiedEmployer, "A");
        persistJob(verifiedEmployer, "B-draft", JobStatus.DRAFT);

        mvc.perform(get("/api/v1/employers/me/jobs")
                        .param("status", "ACTIVE")
                        .header("Authorization", "Bearer " + verifiedToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items").isArray())
                .andExpect(jsonPath("$.items[0].status").value("ACTIVE"))
                .andExpect(jsonPath("$.total").value(1));
    }

    @Test
    void invalidPayloadReturnsValidationProblem() throws Exception {
        mvc.perform(post("/api/v1/jobs")
                        .header("Authorization", "Bearer " + verifiedToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"","description":"x"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("validation_failed"));
    }

    // ============= helpers =============
    private UUID createDraft(final String token, final String title) throws Exception {
        final MvcResult r = mvc.perform(post("/api/v1/jobs")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jobBody(title, 19.076, 72.8777)))
                .andExpect(status().isCreated())
                .andReturn();
        return UUID.fromString(json.readTree(r.getResponse().getContentAsString()).get("id").asText());
    }

    private static String jobBody(final String title, final double lat, final double lng) {
        return """
                {
                  "title":"%s",
                  "description":"This role builds production systems at scale.",
                  "skillsRequired":["java","spring"],
                  "jobType":"FULL_TIME",
                  "workMode":"ONSITE",
                  "experienceMin":2,
                  "experienceMax":8,
                  "salaryMin":50000,
                  "salaryMax":80000,
                  "salaryPeriod":"MONTHLY",
                  "currency":"INR",
                  "location":{"latitude":%s,"longitude":%s},
                  "city":"Mumbai",
                  "vacancies":1
                }
                """.formatted(title, lat, lng);
    }

    private User persistUser(final UserRole role, final String tag, final String name) {
        final User u = new User();
        u.setPhone("+919900" + tag + (System.nanoTime() % 1_000_000));
        u.setRole(role);
        u.setStatus(UserStatus.ACTIVE);
        u.setFullName(name);
        u.setNotificationPrefs(User.defaultNotificationPrefs());
        return users.save(u);
    }

    private EmployerProfile persistEmployer(final User u, final String company, final boolean verified) {
        final EmployerProfile e = new EmployerProfile();
        e.setUser(u);
        e.setCompanyName(company);
        e.setVerified(verified);
        e.setCity("Mumbai");
        return employers.save(e);
    }

    private JobseekerProfile persistSeeker(final User u) {
        final JobseekerProfile p = new JobseekerProfile();
        p.setUser(u);
        return seekers.save(p);
    }

    private Job persistJob(final EmployerProfile owner, final String title, final JobStatus status) {
        final Job j = new Job();
        j.setEmployer(owner);
        j.setTitle(title);
        j.setSlug(title.toLowerCase().replaceAll("[^a-z0-9]+", "-") + "-" + System.nanoTime());
        j.setDescription("Persisted directly for the test.");
        j.setJobType(JobType.FULL_TIME);
        j.setWorkMode(WorkMode.ONSITE);
        j.setLocation(GeoUtils.toPoint(19.076, 72.8777));
        j.setCity("Mumbai");
        j.setStatus(status);
        if (status == JobStatus.ACTIVE) j.setPublishedAt(OffsetDateTime.now());
        return jobs.save(j);
    }

    private Job persistActiveJob(final EmployerProfile owner, final String title) {
        return persistJob(owner, title, JobStatus.ACTIVE);
    }
}
