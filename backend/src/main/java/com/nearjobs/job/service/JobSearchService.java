package com.nearjobs.job.service;

import com.nearjobs.common.config.AppProperties;
import com.nearjobs.common.exception.BadRequestException;
import com.nearjobs.job.dto.JobSearchHitResponse;
import com.nearjobs.job.dto.JobSearchRequest;
import com.nearjobs.job.repository.JobRepository;
import com.nearjobs.job.repository.dto.JobSearchHit;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Read-side service that wraps the native PostGIS search query and returns
 * pageable {@link JobSearchHitResponse} envelopes. Radius is clamped against
 * {@code nearjobs.search.max-radius-km} so the database never has to evaluate
 * a half-Earth ST_DWithin call.
 */
@Service
public class JobSearchService {

    private final JobRepository jobs;
    private final AppProperties.Search cfg;

    public JobSearchService(final JobRepository jobs, final AppProperties props) {
        this.jobs = jobs;
        this.cfg  = props.search();
    }

    @Transactional(readOnly = true)
    public Page<JobSearchHitResponse> search(final JobSearchRequest req) {
        if (req.latitude() == null || req.longitude() == null) {
            throw new BadRequestException("latitude and longitude are required for search");
        }
        final double radiusKm = clampRadius(req.radiusKm());
        final int page = req.safePage();
        final int size = req.safeSize();
        final int offset = page * size;

        final List<JobSearchHit> hits = jobs.search(
                req.keyword(),
                req.latitude(),
                req.longitude(),
                radiusKm,
                req.jobType() == null ? null : req.jobType().name(),
                req.workMode() == null ? null : req.workMode().name(),
                req.salaryMin() == null ? null : req.salaryMin().doubleValue(),
                size,
                offset);

        final long total = jobs.countSearch(
                req.keyword(),
                req.latitude(),
                req.longitude(),
                radiusKm,
                req.jobType() == null ? null : req.jobType().name(),
                req.workMode() == null ? null : req.workMode().name(),
                req.salaryMin() == null ? null : req.salaryMin().doubleValue());

        return new PageImpl<>(
                hits.stream().map(JobSearchHitResponse::from).toList(),
                PageRequest.of(page, size),
                total);
    }

    private double clampRadius(final Integer requestedKm) {
        if (requestedKm == null) return cfg.defaultRadiusKm();
        if (requestedKm < 1) return 1.0;
        return Math.min(requestedKm, cfg.maxRadiusKm());
    }
}
