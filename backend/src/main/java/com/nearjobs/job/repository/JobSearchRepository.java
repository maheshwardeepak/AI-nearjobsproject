package com.nearjobs.job.repository;

import com.nearjobs.job.repository.dto.JobSearchHit;

import java.util.List;

/**
 * Custom repository fragment for the geo + full-text search query. Splitting
 * it from {@link JobRepository} keeps the native SQL out of the proxy
 * interface and lets us mock or swap implementations in tests.
 */
public interface JobSearchRepository {

    /**
     * Search active jobs near a coordinate. Results are ranked by a weighted
     * combination of full-text relevance (40%), geographic proximity (40%) and
     * recency (20%). The radius is clamped server-side; callers should not
     * trust client-supplied values beyond {@code maxRadiusKm}.
     *
     * @param keyword     full-text query (may be {@code null} or blank)
     * @param latitude    centre latitude
     * @param longitude   centre longitude
     * @param radiusKm    search radius in kilometres
     * @param jobType     optional job-type filter (Postgres enum string) — may be null
     * @param workMode    optional work-mode filter — may be null
     * @param salaryMin   optional minimum salary — may be null
     * @param limit       max hits
     * @param offset      pagination offset
     */
    List<JobSearchHit> search(String keyword,
                              double latitude,
                              double longitude,
                              double radiusKm,
                              String jobType,
                              String workMode,
                              Double salaryMin,
                              int limit,
                              int offset);

    /** Total number of active jobs that match the same predicates as {@link #search}. */
    long countSearch(String keyword,
                     double latitude,
                     double longitude,
                     double radiusKm,
                     String jobType,
                     String workMode,
                     Double salaryMin);
}
