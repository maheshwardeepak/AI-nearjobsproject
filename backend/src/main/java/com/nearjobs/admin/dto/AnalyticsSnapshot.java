package com.nearjobs.admin.dto;

import java.util.Map;

/**
 * Compact dashboard payload returned by {@code GET /admin/analytics}.
 * Counts are computed on demand; for high-volume deployments this should be
 * replaced with a materialised view refreshed on a schedule.
 */
public record AnalyticsSnapshot(
        Map<String, Long> users,            // by status
        Map<String, Long> usersByRole,
        Map<String, Long> jobs,             // by status
        Map<String, Long> applications,     // by status
        Map<String, Long> reports,          // by status
        long              activeJobs,
        long              verifiedEmployers,
        long              totalJobs,
        long              totalUsers,
        long              totalApplications,
        long              openReports
) {}
