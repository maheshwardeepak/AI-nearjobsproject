package com.nearjobs.admin.service;

import com.nearjobs.admin.domain.ReportStatus;
import com.nearjobs.admin.dto.AnalyticsSnapshot;
import com.nearjobs.admin.repository.ReportRepository;
import com.nearjobs.application.domain.ApplicationStatus;
import com.nearjobs.application.repository.ApplicationRepository;
import com.nearjobs.job.domain.JobStatus;
import com.nearjobs.job.repository.JobRepository;
import com.nearjobs.user.domain.UserRole;
import com.nearjobs.user.domain.UserStatus;
import com.nearjobs.user.repository.EmployerProfileRepository;
import com.nearjobs.user.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Lightweight admin analytics. Each call iterates the (small) enums so we
 * never pull all rows; the underlying COUNT(*) queries are sargable on
 * indexed columns ({@code users.role}, {@code users.status},
 * {@code jobs.status}, etc.).
 */
@Service
public class AdminAnalyticsService {

    private final UserRepository users;
    private final JobRepository jobs;
    private final ApplicationRepository applications;
    private final ReportRepository reports;
    private final EmployerProfileRepository employers;

    public AdminAnalyticsService(final UserRepository users,
                                 final JobRepository jobs,
                                 final ApplicationRepository applications,
                                 final ReportRepository reports,
                                 final EmployerProfileRepository employers) {
        this.users = users;
        this.jobs = jobs;
        this.applications = applications;
        this.reports = reports;
        this.employers = employers;
    }

    @Transactional(readOnly = true)
    public AnalyticsSnapshot snapshot() {
        final Map<String, Long> usersByStatus = new LinkedHashMap<>();
        for (final UserStatus s : UserStatus.values()) {
            usersByStatus.put(s.name(), users.countByStatus(s));
        }
        final Map<String, Long> usersByRole = new LinkedHashMap<>();
        for (final UserRole r : UserRole.values()) {
            usersByRole.put(r.name(), users.countByRole(r));
        }

        final Map<String, Long> jobsByStatus = new LinkedHashMap<>();
        long activeJobs = 0;
        for (final JobStatus s : JobStatus.values()) {
            final long n = jobs.countByStatus(s);
            jobsByStatus.put(s.name(), n);
            if (s == JobStatus.ACTIVE) activeJobs = n;
        }

        final Map<String, Long> appsByStatus = new LinkedHashMap<>();
        for (final ApplicationStatus s : ApplicationStatus.values()) {
            appsByStatus.put(s.name(), applications.countByStatus(s));
        }

        final Map<String, Long> reportsByStatus = new LinkedHashMap<>();
        long openReports = 0;
        for (final ReportStatus s : ReportStatus.values()) {
            final long n = reports.countByStatus(s);
            reportsByStatus.put(s.name(), n);
            if (s == ReportStatus.OPEN) openReports = n;
        }

        return new AnalyticsSnapshot(
                usersByStatus,
                usersByRole,
                jobsByStatus,
                appsByStatus,
                reportsByStatus,
                activeJobs,
                employers.countByVerified(true),
                jobs.count(),
                users.count(),
                applications.count(),
                openReports);
    }

}
