package com.nearjobs.application.web;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nearjobs.application.repository.ApplicationRepository;
import com.nearjobs.auth.jwt.JwtService;
import com.nearjobs.common.geo.GeoUtils;
import com.nearjobs.job.domain.Job;
import com.nearjobs.job.domain.JobStatus;
import com.nearjobs.job.domain.JobType;
import com.nearjobs.job.domain.WorkMode;
import com.nearjobs.job.repository.JobRepository;
import com.nearjobs.notification.repository.NotificationRepository;
import com.nearjobs.support.AbstractIntegrationTest;
import com.nearjobs.user.domain.EmployerProfile;
import com.nearjobs.user.domain.JobseekerProfile;
import com.nearjobs.user.domain.User;
import com.nearjobs.user.domain.UserRole;
import com.nearjobs.user.domain.UserStatus;
import com.nearjobs.user.repository.EmployerProfileRepository;
import com.nearjobs.user.repository.JobseekerProfileRepository;
import com.nearjobs.user.repository.UserRepository;
import org.awaitility.Awaitility;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Full HTTP integration test for the application + saved-jobs + notifications
 * pipeline. Covers:
 * <ul>
 *   <li>Apply happy path → 201 + employer notification persisted asynchronously</li>
 *   <li>Duplicate apply → 409</li>
 *   <li>Apply to non-ACTIVE job → 409</li>
 *   <li>Withdraw by applicant; another jobseeker forbidden</li>
 *   <li>Employer status update with state-machine guard
 *       (SUBMITTED → SHORTLISTED → INTERVIEW_SCHEDULED → HIRED), illegal jump rejected</li>
 *   <li>Employer cannot withdraw; only applicant can</li>
 *   <li>Auto-flip SUBMITTED → VIEWED on employer GET</li>
 *   <li>Saved-jobs save/unsave/list with duplicate-save 409 and unsave 404 on missing</li>
 *   <li>Cross-account access denied (other employer can't view applications)</li>
 * </ul>
 */
@AutoConfigureMockMvc
class ApplicationApiTest extends AbstractIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired JwtService jwt;
    @Autowired UserRepository users;
    @Autowired EmployerProfileRepository employers;
    @Autowired JobseekerProfileRepository seekers;
    @Autowired JobRepository jobs;
    @Autowired ApplicationRepository applications;
    @Autowired NotificationRepository notifications;

    private User employerUser, otherEmployerUser, seekerUser, otherSeekerUser;
    private EmployerProfile employer, otherEmployer;
    private JobseekerProfile seeker, otherSeeker;
    private Job activeJob;
    private String employerToken, otherEmployerToken, seekerToken, otherSeekerToken;

    @BeforeEach
    void seed() {
        employerUser      = persistUser(UserRole.EMPLOYER, "e");
        otherEmployerUser = persistUser(UserRole.EMPLOYER, "x");
        seekerUser        = persistUser(UserRole.JOBSEEKER, "s");
        otherSeekerUser   = persistUser(UserRole.JOBSEEKER, "y");

        employer      = persistEmployer(employerUser, "Test Co", true);
        otherEmployer = persistEmployer(otherEmployerUser, "Rival Co", true);
        seeker        = persistSeeker(seekerUser);
        otherSeeker   = persistSeeker(otherSeekerUser);
        activeJob     = persistActiveJob(employer, "Senior Engineer");

        employerToken      = jwt.issueAccessToken(employerUser);
        otherEmployerToken = jwt.issueAccessToken(otherEmployerUser);
        seekerToken        = jwt.issueAccessToken(seekerUser);
        otherSeekerToken   = jwt.issueAccessToken(otherSeekerUser);
    }

    @AfterEach
    void cleanup() {
        applications.deleteAll();
        notifications.deleteAll();
        jobs.deleteAll();
        users.deleteAll(java.util.List.of(employerUser, otherEmployerUser, seekerUser, otherSeekerUser));
    }

    // =================================================================
    // Apply flow
    // =================================================================
    @Test
    void applyHappyPathReturns201AndPersistsApplicationPlusEmployerNotificationAsync() throws Exception {
        final MvcResult r = mvc.perform(post("/api/v1/jobs/" + activeJob.getId() + "/apply")
                        .header("Authorization", "Bearer " + seekerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"coverLetter":"Excited to join.","expectedSalary":75000}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("SUBMITTED"))
                .andExpect(jsonPath("$.statusHistory").isArray())
                .andReturn();

        final UUID appId = UUID.fromString(json.readTree(r.getResponse().getContentAsString()).get("id").asText());
        assertThat(applications.findById(appId)).isPresent();

        // Notification fan-out is async — wait until the in-app row appears.
        Awaitility.await().atMost(Duration.ofSeconds(5)).untilAsserted(() ->
                assertThat(notifications.countByUserIdAndReadAtIsNull(employerUser.getId()))
                        .isGreaterThanOrEqualTo(1));
    }

    @Test
    void duplicateApplyReturns409Conflict() throws Exception {
        applyOnce();

        mvc.perform(post("/api/v1/jobs/" + activeJob.getId() + "/apply")
                        .header("Authorization", "Bearer " + seekerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"coverLetter":"Trying again."}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("already applied")));
    }

    @Test
    void applyingToNonActiveJobReturns409() throws Exception {
        final Job draft = persistJob(employer, "Draft Role", JobStatus.DRAFT);
        mvc.perform(post("/api/v1/jobs/" + draft.getId() + "/apply")
                        .header("Authorization", "Bearer " + seekerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"coverLetter":"x"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("not accepting")));
    }

    @Test
    void employerCannotApplyToOwnJob() throws Exception {
        mvc.perform(post("/api/v1/jobs/" + activeJob.getId() + "/apply")
                        .header("Authorization", "Bearer " + employerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"coverLetter":"x"}
                                """))
                .andExpect(status().isForbidden());
    }

    // =================================================================
    // Withdraw
    // =================================================================
    @Test
    void applicantCanWithdrawAndNoOneElseCan() throws Exception {
        final UUID appId = applyOnce();

        // Other jobseeker cannot withdraw.
        mvc.perform(post("/api/v1/applications/" + appId + "/withdraw")
                        .header("Authorization", "Bearer " + otherSeekerToken))
                .andExpect(status().isForbidden());

        // Original applicant can.
        mvc.perform(post("/api/v1/applications/" + appId + "/withdraw")
                        .header("Authorization", "Bearer " + seekerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("WITHDRAWN"));

        // Withdrawing again is a 409 (terminal state).
        mvc.perform(post("/api/v1/applications/" + appId + "/withdraw")
                        .header("Authorization", "Bearer " + seekerToken))
                .andExpect(status().isConflict());
    }

    // =================================================================
    // Employer status updates with state-machine guard
    // =================================================================
    @Test
    void employerStatusUpdatesObeyStateMachineAndIllegalJumpsAreRejected() throws Exception {
        final UUID appId = applyOnce();

        // SUBMITTED -> HIRED is illegal (must pass through SHORTLISTED/INTERVIEW_SCHEDULED).
        mvc.perform(post("/api/v1/applications/" + appId + "/status")
                        .header("Authorization", "Bearer " + employerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status":"HIRED","notes":"too eager"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("Illegal application transition")));

        // SUBMITTED -> SHORTLISTED OK
        mvc.perform(post("/api/v1/applications/" + appId + "/status")
                        .header("Authorization", "Bearer " + employerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status":"SHORTLISTED","notes":"strong fit"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SHORTLISTED"))
                .andExpect(jsonPath("$.employerNotes").value("strong fit"));

        // SHORTLISTED -> INTERVIEW_SCHEDULED OK
        mvc.perform(post("/api/v1/applications/" + appId + "/status")
                        .header("Authorization", "Bearer " + employerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status":"INTERVIEW_SCHEDULED"}
                                """))
                .andExpect(status().isOk());

        // INTERVIEW_SCHEDULED -> HIRED OK (status_history grows)
        final MvcResult finalResult = mvc.perform(post("/api/v1/applications/" + appId + "/status")
                        .header("Authorization", "Bearer " + employerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status":"HIRED"}
                                """))
                .andExpect(status().isOk())
                .andReturn();
        final JsonNode tree = json.readTree(finalResult.getResponse().getContentAsString());
        assertThat(tree.get("statusHistory").size()).isGreaterThanOrEqualTo(3);
    }

    @Test
    void employerCannotForceWithdraw() throws Exception {
        final UUID appId = applyOnce();
        mvc.perform(post("/api/v1/applications/" + appId + "/status")
                        .header("Authorization", "Bearer " + employerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status":"WITHDRAWN"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("Employers cannot withdraw")));
    }

    @Test
    void otherEmployerCannotUpdateMyApplicants() throws Exception {
        final UUID appId = applyOnce();
        mvc.perform(post("/api/v1/applications/" + appId + "/status")
                        .header("Authorization", "Bearer " + otherEmployerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status":"REJECTED"}
                                """))
                .andExpect(status().isForbidden());
    }

    @Test
    void employerGetAutoFlipsSubmittedToViewed() throws Exception {
        final UUID appId = applyOnce();
        // Initial status is SUBMITTED.
        assertThat(applications.findById(appId).orElseThrow().getStatus().name()).isEqualTo("SUBMITTED");

        mvc.perform(get("/api/v1/applications/" + appId)
                        .header("Authorization", "Bearer " + employerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("VIEWED"));
    }

    @Test
    void employerListsAndFiltersWork() throws Exception {
        applyOnce();

        mvc.perform(get("/api/v1/employers/me/applications")
                        .header("Authorization", "Bearer " + employerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].status").exists())
                .andExpect(jsonPath("$.total").value(1));

        mvc.perform(get("/api/v1/jobs/" + activeJob.getId() + "/applications")
                        .param("status", "SUBMITTED")
                        .header("Authorization", "Bearer " + employerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1));
    }

    @Test
    void jobseekerListsTheirApplications() throws Exception {
        applyOnce();
        mvc.perform(get("/api/v1/jobseekers/me/applications")
                        .header("Authorization", "Bearer " + seekerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.items[0].status").value("SUBMITTED"));
    }

    // =================================================================
    // Saved jobs
    // =================================================================
    @Test
    void savedJobsHappyPathAndDuplicateAndMissing() throws Exception {
        // Save
        mvc.perform(post("/api/v1/jobseekers/me/saved-jobs/" + activeJob.getId())
                        .header("Authorization", "Bearer " + seekerToken))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.job.id").value(activeJob.getId().toString()));

        // Duplicate save
        mvc.perform(post("/api/v1/jobseekers/me/saved-jobs/" + activeJob.getId())
                        .header("Authorization", "Bearer " + seekerToken))
                .andExpect(status().isConflict());

        // List
        mvc.perform(get("/api/v1/jobseekers/me/saved-jobs")
                        .header("Authorization", "Bearer " + seekerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1));

        // Unsave
        mvc.perform(delete("/api/v1/jobseekers/me/saved-jobs/" + activeJob.getId())
                        .header("Authorization", "Bearer " + seekerToken))
                .andExpect(status().isOk());

        // Unsave when nothing is saved
        mvc.perform(delete("/api/v1/jobseekers/me/saved-jobs/" + activeJob.getId())
                        .header("Authorization", "Bearer " + seekerToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void savingNonActiveJobIsBlocked() throws Exception {
        final Job paused = persistJob(employer, "Paused Role", JobStatus.PAUSED);
        mvc.perform(post("/api/v1/jobseekers/me/saved-jobs/" + paused.getId())
                        .header("Authorization", "Bearer " + seekerToken))
                .andExpect(status().isConflict());
    }

    // =================================================================
    // Notifications surface
    // =================================================================
    @Test
    void notificationsListAndUnreadCountReflectFanOut() throws Exception {
        applyOnce();

        Awaitility.await().atMost(Duration.ofSeconds(5)).untilAsserted(() ->
                mvc.perform(get("/api/v1/notifications/unread-count")
                                .header("Authorization", "Bearer " + employerToken))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.data.count").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1))));

        // List + mark-all-read
        mvc.perform(get("/api/v1/notifications")
                        .header("Authorization", "Bearer " + employerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].title").value(org.hamcrest.Matchers.containsString("application")));

        mvc.perform(post("/api/v1/notifications/read-all")
                        .header("Authorization", "Bearer " + employerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.updated").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)));

        mvc.perform(get("/api/v1/notifications/unread-count")
                        .header("Authorization", "Bearer " + employerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.count").value(0));
    }

    // ============= helpers =============
    private UUID applyOnce() throws Exception {
        final MvcResult r = mvc.perform(post("/api/v1/jobs/" + activeJob.getId() + "/apply")
                        .header("Authorization", "Bearer " + seekerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"coverLetter":"Hello"}
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        return UUID.fromString(json.readTree(r.getResponse().getContentAsString()).get("id").asText());
    }

    private User persistUser(final UserRole role, final String tag) {
        final User u = new User();
        u.setPhone("+919900" + tag + (System.nanoTime() % 1_000_000));
        u.setEmail(tag + "-" + System.nanoTime() + "@nj.test");
        u.setRole(role);
        u.setStatus(UserStatus.ACTIVE);
        u.setFullName("User-" + tag);
        u.setNotificationPrefs(User.defaultNotificationPrefs());
        return users.save(u);
    }

    private EmployerProfile persistEmployer(final User u, final String name, final boolean verified) {
        final EmployerProfile e = new EmployerProfile();
        e.setUser(u);
        e.setCompanyName(name);
        e.setVerified(verified);
        e.setCity("Mumbai");
        return employers.save(e);
    }

    private JobseekerProfile persistSeeker(final User u) {
        final JobseekerProfile p = new JobseekerProfile();
        p.setUser(u);
        return seekers.save(p);
    }

    private Job persistActiveJob(final EmployerProfile owner, final String title) {
        return persistJob(owner, title, JobStatus.ACTIVE);
    }

    private Job persistJob(final EmployerProfile owner, final String title, final JobStatus status) {
        final Job j = new Job();
        j.setEmployer(owner);
        j.setTitle(title);
        j.setSlug(title.toLowerCase().replaceAll("[^a-z0-9]+", "-") + "-" + System.nanoTime());
        j.setDescription("Built directly in the test seed.");
        j.setJobType(JobType.FULL_TIME);
        j.setWorkMode(WorkMode.ONSITE);
        j.setLocation(GeoUtils.toPoint(19.076, 72.8777));
        j.setCity("Mumbai");
        j.setStatus(status);
        if (status == JobStatus.ACTIVE) j.setPublishedAt(OffsetDateTime.now());
        return jobs.save(j);
    }
}
