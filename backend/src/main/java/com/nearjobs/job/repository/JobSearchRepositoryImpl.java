package com.nearjobs.job.repository;

import com.nearjobs.job.repository.dto.JobSearchHit;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * PostGIS-backed implementation of {@link JobSearchRepository}.
 *
 * <p>The query uses {@code ST_DWithin} on the GIST index for the radius
 * predicate (sargable, fast even on millions of rows), {@code ST_Distance}
 * for ranking, and {@code ts_rank_cd} on the generated {@code search_vector}
 * for textual relevance. The final ordering combines the three signals into
 * a single score so we can paginate deterministically.
 */
@Repository
public class JobSearchRepositoryImpl implements JobSearchRepository {

    @PersistenceContext
    private EntityManager em;

    private static final String BASE_FROM = """
            FROM jobs j
            JOIN employer_profiles e ON e.id = j.employer_id
            WHERE j.status = 'ACTIVE'
              AND ST_DWithin(j.location, CAST(ST_MakePoint(:lng, :lat) AS geography), :radiusMeters)
              AND (CAST(:jobType AS text) IS NULL OR j.job_type = CAST(:jobType AS text))
              AND (CAST(:workMode AS text) IS NULL OR j.work_mode = CAST(:workMode AS text))
              AND (:salaryMin IS NULL OR j.salary_max IS NULL OR j.salary_max >= :salaryMin)
              AND (CAST(:keyword AS text) IS NULL OR CAST(:keyword AS text) = ''
                   OR j.search_vector @@ plainto_tsquery('simple', CAST(:keyword AS text)))
            """;

    @Override
    public List<JobSearchHit> search(final String keyword,
                                     final double latitude,
                                     final double longitude,
                                     final double radiusKm,
                                     final String jobType,
                                     final String workMode,
                                     final Double salaryMin,
                                     final int limit,
                                     final int offset) {

        final String sql = """
                SELECT
                  j.id, j.slug, j.title, j.city, j.job_type, j.work_mode,
                  j.salary_min, j.salary_max, j.currency,
                  e.id AS employer_id, e.company_name,
                  ST_Distance(j.location, CAST(ST_MakePoint(:lng, :lat) AS geography)) AS distance_m,
                  CASE
                    WHEN :keyword IS NULL OR :keyword = '' THEN 0
                    ELSE ts_rank_cd(j.search_vector, plainto_tsquery('simple', CAST(:keyword AS text)))
                  END AS relevance,
                  j.published_at
                """ + BASE_FROM + """
                ORDER BY
                  (
                    0.4 * COALESCE(
                      CASE
                        WHEN :keyword IS NULL OR :keyword = '' THEN 0
                        ELSE ts_rank_cd(j.search_vector, plainto_tsquery('simple', CAST(:keyword AS text)))
                      END, 0
                    ) +
                    0.4 * (1.0 - LEAST(
                      ST_Distance(j.location, CAST(ST_MakePoint(:lng, :lat) AS geography)) / NULLIF(:radiusMeters, 0),
                      1.0)) +
                    0.2 * (1.0 / (1.0 + EXTRACT(EPOCH FROM (NOW() - COALESCE(j.published_at, j.created_at))) / 86400.0))
                  ) DESC
                LIMIT :limit OFFSET :offset
                """;

        final Query q = em.createNativeQuery(sql);
        bindCommon(q, keyword, latitude, longitude, radiusKm, jobType, workMode, salaryMin);
        q.setParameter("limit", limit);
        q.setParameter("offset", offset);

        final List<Object[]> rows = q.getResultList();
        final List<JobSearchHit> hits = new ArrayList<>(rows.size());
        for (final Object[] r : rows) {
            hits.add(new JobSearchHit(
                    asUuid(r[0]),
                    (String) r[1],
                    (String) r[2],
                    (String) r[3],
                    (String) r[4],
                    (String) r[5],
                    asBigDecimal(r[6]),
                    asBigDecimal(r[7]),
                    (String) r[8],
                    asUuid(r[9]),
                    (String) r[10],
                    asDouble(r[11]),
                    asDouble(r[12]),
                    asTimestamp(r[13])
            ));
        }
        return hits;
    }

    @Override
    public long countSearch(final String keyword,
                            final double latitude,
                            final double longitude,
                            final double radiusKm,
                            final String jobType,
                            final String workMode,
                            final Double salaryMin) {
        final String sql = "SELECT COUNT(*) " + BASE_FROM;
        final Query q = em.createNativeQuery(sql);
        bindCommon(q, keyword, latitude, longitude, radiusKm, jobType, workMode, salaryMin);
        final Object out = q.getSingleResult();
        return ((Number) out).longValue();
    }

    private static void bindCommon(final Query q,
                                   final String keyword,
                                   final double latitude,
                                   final double longitude,
                                   final double radiusKm,
                                   final String jobType,
                                   final String workMode,
                                   final Double salaryMin) {
        q.setParameter("keyword",      keyword == null ? "" : keyword.trim());
        q.setParameter("lat",          latitude);
        q.setParameter("lng",          longitude);
        q.setParameter("radiusMeters", radiusKm * 1000.0);
        q.setParameter("jobType",      jobType);
        q.setParameter("workMode",     workMode);
        q.setParameter("salaryMin",    salaryMin);
    }

    // ---- coercion helpers (JDBC returns Object[] of varying concrete types) ----
    private static UUID asUuid(final Object v) {
        if (v == null) return null;
        if (v instanceof UUID u) return u;
        return UUID.fromString(v.toString());
    }
    private static BigDecimal asBigDecimal(final Object v) {
        if (v == null) return null;
        if (v instanceof BigDecimal b) return b;
        if (v instanceof Number n) return BigDecimal.valueOf(n.doubleValue());
        return new BigDecimal(v.toString());
    }
    private static Double asDouble(final Object v) {
        if (v == null) return null;
        if (v instanceof Number n) return n.doubleValue();
        return Double.parseDouble(v.toString());
    }
    private static OffsetDateTime asTimestamp(final Object v) {
        if (v == null) return null;
        if (v instanceof OffsetDateTime o) return o;
        if (v instanceof java.sql.Timestamp t) return t.toInstant().atOffset(java.time.ZoneOffset.UTC);
        return null;
    }
}
