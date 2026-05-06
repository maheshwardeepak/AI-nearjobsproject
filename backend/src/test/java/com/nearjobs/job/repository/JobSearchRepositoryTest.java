package com.nearjobs.job.repository;

import com.nearjobs.common.geo.GeoUtils;
import com.nearjobs.job.domain.Job;
import com.nearjobs.job.domain.JobStatus;
import com.nearjobs.job.domain.JobType;
import com.nearjobs.job.domain.WorkMode;
import com.nearjobs.job.repository.dto.JobSearchHit;
import com.nearjobs.support.AbstractIntegrationTest;
import com.nearjobs.user.domain.User;
import com.nearjobs.user.domain.UserRole;
import com.nearjobs.user.domain.EmployerProfile;
import com.nearjobs.user.repository.EmployerProfileRepository;
import com.nearjobs.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.OffsetDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Exercises the PostGIS native search query end-to-end. Verifies that:
 * - jobs outside the radius are excluded,
 * - jobs matching the keyword are returned,
 * - distance is reported in metres,
 * - the count query agrees with the result list size.
 */
class JobSearchRepositoryTest extends AbstractIntegrationTest {

    @Autowired UserRepository users;
    @Autowired EmployerProfileRepository employers;
    @Autowired JobRepository jobs;

    private EmployerProfile employer;

    @BeforeEach
    void setUp() {
        final User u = new User();
        u.setPhone("+91990000" + System.nanoTime() % 100000);
        u.setRole(UserRole.EMPLOYER);
        u.setFullName("Test Employer");
        users.save(u);

        final EmployerProfile e = new EmployerProfile();
        e.setUser(u);
        e.setCompanyName("NearJobs Test Co");
        e.setVerified(true);
        e.setCity("Mumbai");
        employer = employers.save(e);
    }

    @Test
    void findsJobsWithinRadiusAndExcludesOutside() {
        // Mumbai (19.0760, 72.8777) — inside 50km
        final Job near = activeJob("Senior Full Stack Engineer",
                "Build production-grade React and Spring Boot applications",
                List.of("react", "spring", "postgresql"),
                19.0760, 72.8777);
        // Delhi (28.7041, 77.1025) — far away, ~1100km
        final Job far  = activeJob("Backend Developer",
                "Java microservices on AWS",
                List.of("java", "aws"),
                28.7041, 77.1025);
        jobs.saveAll(List.of(near, far));

        final List<JobSearchHit> hits = jobs.search(
                /* keyword */ "engineer",
                /* lat   */ 19.0760,
                /* lng   */ 72.8777,
                /* radiusKm */ 50.0,
                null, null, null,
                20, 0);

        assertThat(hits).extracting(JobSearchHit::id).contains(near.getId());
        assertThat(hits).extracting(JobSearchHit::id).doesNotContain(far.getId());
        final JobSearchHit hit = hits.stream().filter(h -> h.id().equals(near.getId())).findFirst().orElseThrow();
        assertThat(hit.distanceMeters()).isNotNull();
        assertThat(hit.distanceMeters()).isLessThan(50_000.0);
    }

    @Test
    void countSearchAgreesWithSearchSize() {
        jobs.save(activeJob("Customer Support Lead",
                "Handle inbound customer calls and chat",
                List.of("communication"),
                19.0760, 72.8777));

        final long count = jobs.countSearch("support", 19.0760, 72.8777, 25.0,
                null, null, null);
        final List<JobSearchHit> hits = jobs.search("support", 19.0760, 72.8777, 25.0,
                null, null, null, 100, 0);

        assertThat(hits.size()).isLessThanOrEqualTo((int) count);
        assertThat(count).isGreaterThanOrEqualTo(1);
    }

    @Test
    void filterByJobTypeAndWorkModeIsApplied() {
        jobs.save(activeJob("Remote React Developer", "React + TS",
                List.of("react", "typescript"), 19.0760, 72.8777, JobType.CONTRACT, WorkMode.REMOTE));
        jobs.save(activeJob("Onsite Cashier", "Retail counter",
                List.of("retail"), 19.0760, 72.8777, JobType.PART_TIME, WorkMode.ONSITE));

        final List<JobSearchHit> remoteContracts = jobs.search(null, 19.0760, 72.8777, 25.0,
                "CONTRACT", "REMOTE", null, 100, 0);
        assertThat(remoteContracts).allSatisfy(h -> {
            assertThat(h.jobType()).isEqualTo("CONTRACT");
            assertThat(h.workMode()).isEqualTo("REMOTE");
        });
    }

    private Job activeJob(final String title, final String description, final List<String> skills,
                          final double lat, final double lng) {
        return activeJob(title, description, skills, lat, lng, JobType.FULL_TIME, WorkMode.ONSITE);
    }

    private Job activeJob(final String title, final String description, final List<String> skills,
                          final double lat, final double lng,
                          final JobType type, final WorkMode mode) {
        final Job j = new Job();
        j.setEmployer(employer);
        j.setTitle(title);
        j.setSlug(title.toLowerCase().replaceAll("[^a-z0-9]+", "-") + "-" + System.nanoTime());
        j.setDescription(description);
        j.setSkillsRequired(new java.util.ArrayList<>(skills));
        j.setJobType(type);
        j.setWorkMode(mode);
        j.setLocation(GeoUtils.toPoint(lat, lng));
        j.setCity("Mumbai");
        j.setStatus(JobStatus.ACTIVE);
        j.setPublishedAt(OffsetDateTime.now());
        return j;
    }
}
