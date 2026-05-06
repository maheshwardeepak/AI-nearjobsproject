package com.nearjobs.admin.web;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nearjobs.admin.domain.ReportStatus;
import com.nearjobs.admin.repository.ReportRepository;
import com.nearjobs.application.repository.ApplicationRepository;
import com.nearjobs.auth.jwt.JwtService;
import com.nearjobs.common.audit.AuditLog;
import com.nearjobs.common.audit.AuditLogRepository;
import com.nearjobs.common.geo.GeoUtils;
import com.nearjobs.job.domain.Job;
import com.nearjobs.job.domain.JobStatus;
import com.nearjobs.job.domain.JobType;
import com.nearjobs.job.domain.WorkMode;
import com.nearjobs.job.repository.JobRepository;
import com.nearjobs.notification.repository.NotificationRepository;
import com.nearjobs.support.AbstractIntegrationTest;
import com.nearjobs.user.domain.EmployerProfile;
import com.nearjobs.user.domain.User;
import com.nearjobs.user.domain.UserRole;
import com.nearjobs.user.domain.UserStatus;
import com.nearjobs.user.repository.EmployerProfileRepository;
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
 * End-to-end admin API test. Covers route security (anonymous, jobseeker,
 * employer all blocked), the full job-approval / job-rejection / employer-
 * verification / user-suspension / report-resolution flows, and verifies
 * audit-log rows are written.
 */
@AutoConfigureMockMvc
class AdminApiTest extends AbstractIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired JwtService jwt;
    @Autowired UserRepository users;
    @Autowired EmployerProfileRepository employers;
    @Autowired JobRepository jobs;
    @Autowired ApplicationRepository applications;
    @Autowired ReportRepository reports;
    @Autowired NotificationRepository notifications;
    @Autowired AuditLogRepository auditLogs;

    private User adminUser, employerUser, seekerUser;
    private EmployerProfile employer;
    private String adminToken, employerToken, seekerToken;

    @BeforeEach
    void seed() {
        adminUser    = persistUser(UserRole.ADMIN, "a");
        employerUser = persistUser(UserRole.EMPLOYER, "e");
        seekerUser   = persistUser(UserRole.JOBSEEKER, "s");

        employer = persistEmployer(employerUser, "Employer Co", false);

        adminToken    = jwt.issueAccessToken(adminUser);
        employerToken = jwt.issueAccessToken(employerUser);
        seekerToken   = jwt.issueAccessToken(seekerUser);
    }

    @AfterEach
    void cleanup() {
        applications.deleteAll();
        notifications.deleteAll();
        reports.deleteAll();
        jobs.deleteAll();
        auditLogs.deleteAll();
        users.deleteAll(java.util.List.of(adminUser, employerUser, seekerUser));
    }

    // =================================================================
    // Route security: every /admin route blocks non-admins
    // =================================================================
    @Test
    void anonymousIsBlockedFromAllAdminRoutes() throws Exception {
        for (final String path : adminGetPaths()) {
            mvc.perform(get(path)).andExpect(status().isUnauthorized());
        }
    }

    @Test
    void jobseekerAndEmployerAreForbiddenFromAdminRoutes() throws Exception {
        for (final String path : adminGetPaths()) {
            mvc.perform(get(path).header("Authorization", "Bearer " + seekerToken))
                    .andExpect(status().isForbidden());
            mvc.perform(get(path).header("Authorization", "Bearer " + employerToken))
                    .andExpect(status().isForbidden());
        }
    }

    private static String[] adminGetPaths() {
        return new String[]{
                "/api/v1/admin/users",
                "/api/v1/admin/jobs",
                "/api/v1/admin/reports",
                "/api/v1/admin/analytics"
        };
    }

    // =================================================================
    // User moderation
    // =================================================================
    @Test
    void adminCanSuspendAndReactivateUserWithAuditAndNotification() throws Exception {
        // Suspend
        mvc.perform(post("/api/v1/admin/users/" + employerUser.getId() + "/suspend")
                        .param("reason", "Spam reports")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUSPENDED"));

        assertThat(users.findById(employerUser.getId()).orElseThrow().getStatus())
                .isEqualTo(UserStatus.SUSPENDED);

        // Audit row exists
        assertThat(findAudit("admin.user.update", "user", employerUser.getId())).isNotEmpty();

        // Notification row exists for the user
        assertThat(notifications.countByUserIdAndReadAtIsNull(employerUser.getId()))
                .isGreaterThanOrEqualTo(1);

        // Reactivate
        mvc.perform(post("/api/v1/admin/users/" + employerUser.getId() + "/reactivate")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    void adminPatchRefusesToSetDeletedStatus() throws Exception {
        mvc.perform(patch("/api/v1/admin/users/" + employerUser.getId())
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status":"DELETED"}
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void adminListUsersFiltersByRole() throws Exception {
        mvc.perform(get("/api/v1/admin/users")
                        .param("role", "JOBSEEKER")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[*].role").value(org.hamcrest.Matchers.everyItem(
                        org.hamcrest.Matchers.equalTo("JOBSEEKER"))));
    }

    // =================================================================
    // Job moderation
    // =================================================================
    @Test
    void adminApprovesPendingJobAndEmployerIsNotified() throws Exception {
        final Job pending = persistJob(employer, "Cashier", JobStatus.PENDING_REVIEW);

        mvc.perform(post("/api/v1/admin/jobs/" + pending.getId() + "/approve")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"moderationNotes":"Looks good"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"));

        assertThat(jobs.findById(pending.getId()).orElseThrow().getStatus()).isEqualTo(JobStatus.ACTIVE);
        assertThat(findAudit("admin.job.approve", "job", pending.getId())).isNotEmpty();
        // Employer notified
        assertThat(notifications.countByUserIdAndReadAtIsNull(employerUser.getId()))
                .isGreaterThanOrEqualTo(1);
    }

    @Test
    void adminRejectsJobWithModerationNotes() throws Exception {
        final Job pending = persistJob(employer, "Suspicious Posting", JobStatus.PENDING_REVIEW);

        final MvcResult res = mvc.perform(post("/api/v1/admin/jobs/" + pending.getId() + "/reject")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"moderationNotes":"Insufficient detail; please re-submit with full job description"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"))
                .andReturn();
        final JsonNode body = json.readTree(res.getResponse().getContentAsString());
        // moderationNotes is not in JobResponse, but it's persisted. Verify via DB.
        assertThat(jobs.findById(pending.getId()).orElseThrow().getModerationNotes())
                .contains("Insufficient detail");
        assertThat(body.get("status").asText()).isEqualTo("REJECTED");
        assertThat(findAudit("admin.job.reject", "job", pending.getId())).isNotEmpty();
    }

    @Test
    void approvingActiveJobIsIdempotentAndApprovingClosedReturns409() throws Exception {
        final Job active = persistJob(employer, "Already Active", JobStatus.ACTIVE);
        mvc.perform(post("/api/v1/admin/jobs/" + active.getId() + "/approve")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());

        final Job closed = persistJob(employer, "Already Closed", JobStatus.CLOSED);
        mvc.perform(post("/api/v1/admin/jobs/" + closed.getId() + "/approve")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isConflict());
    }

    @Test
    void adminForceClosesJob() throws Exception {
        final Job active = persistJob(employer, "Bad Job", JobStatus.ACTIVE);
        mvc.perform(post("/api/v1/admin/jobs/" + active.getId() + "/close")
                        .param("reason", "ToS violation")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CLOSED"));
        assertThat(findAudit("admin.job.force_close", "job", active.getId())).isNotEmpty();
    }

    @Test
    void adminVerifyEmployerToggles2ActiveLimit() throws Exception {
        // Verify the employer
        mvc.perform(post("/api/v1/admin/employers/" + employer.getId() + "/verify")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"verified":true,"notes":"Document review passed"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.verified").value(true));

        assertThat(employers.findById(employer.getId()).orElseThrow().isVerified()).isTrue();
        assertThat(findAudit("admin.employer.verify", "employer_profile", employer.getId())).isNotEmpty();

        // Revoke
        mvc.perform(post("/api/v1/admin/employers/" + employer.getId() + "/verify")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"verified":false,"notes":"Verification revoked"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.verified").value(false));
    }

    // =================================================================
    // Reports
    // =================================================================
    @Test
    void userSubmitsReportThenAdminClaimsAndResolves() throws Exception {
        final Job target = persistJob(employer, "Targeted by report", JobStatus.ACTIVE);

        // Jobseeker submits a report
        final MvcResult sub = mvc.perform(post("/api/v1/reports")
                        .header("Authorization", "Bearer " + seekerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"targetType":"JOB","targetId":"%s","reason":"SPAM","details":"Looks like spam"}
                                """.formatted(target.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andReturn();
        final UUID reportId = UUID.fromString(json.readTree(sub.getResponse().getContentAsString()).get("id").asText());

        // Admin lists OPEN reports
        mvc.perform(get("/api/v1/admin/reports")
                        .param("status", "OPEN")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)));

        // Claim it
        mvc.perform(post("/api/v1/admin/reports/" + reportId + "/claim")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REVIEWING"));

        // Resolve it (not dismissed)
        mvc.perform(post("/api/v1/admin/reports/" + reportId + "/resolve")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"dismiss":false,"adminNotes":"Removed listing"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RESOLVED"));

        assertThat(reports.findById(reportId).orElseThrow().getStatus()).isEqualTo(ReportStatus.RESOLVED);
        assertThat(findAudit("admin.report.resolve", "report", reportId)).isNotEmpty();

        // Re-resolving is a 409
        mvc.perform(post("/api/v1/admin/reports/" + reportId + "/resolve")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"dismiss":true}
                                """))
                .andExpect(status().isConflict());
    }

    @Test
    void analyticsSnapshotReturnsCounts() throws Exception {
        persistJob(employer, "A1", JobStatus.ACTIVE);
        persistJob(employer, "P1", JobStatus.PENDING_REVIEW);

        mvc.perform(get("/api/v1/admin/analytics")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalUsers").value(org.hamcrest.Matchers.greaterThanOrEqualTo(3)))
                .andExpect(jsonPath("$.totalJobs").value(org.hamcrest.Matchers.greaterThanOrEqualTo(2)))
                .andExpect(jsonPath("$.activeJobs").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.users.ACTIVE").exists())
                .andExpect(jsonPath("$.usersByRole.ADMIN").exists())
                .andExpect(jsonPath("$.jobs.ACTIVE").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)));
    }

    // =================================================================
    // Helpers
    // =================================================================
    private java.util.List<AuditLog> findAudit(final String action, final String entityType, final UUID entityId) {
        return auditLogs.findByEntityTypeAndEntityId(entityType, entityId,
                        org.springframework.data.domain.PageRequest.of(0, 50)).getContent()
                .stream().filter(a -> action.equals(a.getAction())).toList();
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

    private Job persistJob(final EmployerProfile owner, final String title, final JobStatus status) {
        final Job j = new Job();
        j.setEmployer(owner);
        j.setTitle(title);
        j.setSlug(title.toLowerCase().replaceAll("[^a-z0-9]+", "-") + "-" + System.nanoTime());
        j.setDescription("Test job description.");
        j.setJobType(JobType.FULL_TIME);
        j.setWorkMode(WorkMode.ONSITE);
        j.setLocation(GeoUtils.toPoint(19.076, 72.8777));
        j.setCity("Mumbai");
        j.setStatus(status);
        if (status == JobStatus.ACTIVE) j.setPublishedAt(OffsetDateTime.now());
        return jobs.save(j);
    }
}
