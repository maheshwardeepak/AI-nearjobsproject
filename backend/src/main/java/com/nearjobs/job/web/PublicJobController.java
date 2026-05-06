package com.nearjobs.job.web;

import com.nearjobs.common.web.PageResponse;
import com.nearjobs.job.domain.JobType;
import com.nearjobs.job.domain.WorkMode;
import com.nearjobs.job.dto.JobResponse;
import com.nearjobs.job.dto.JobSearchHitResponse;
import com.nearjobs.job.dto.JobSearchRequest;
import com.nearjobs.job.service.JobSearchService;
import com.nearjobs.job.service.JobService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Public job browse endpoints. Reachable without a JWT thanks to the
 * permitAll matchers in {@code SecurityConfig} ({@code /jobs/search},
 * {@code /jobs/nearby}, {@code /jobs/featured}, {@code /jobs/{slug}/by-slug}).
 */
@RestController
@RequestMapping("${nearjobs.api.base-path}/jobs")
@Tag(name = "Public jobs", description = "Browse, search, slug lookup.")
public class PublicJobController {

    private final JobSearchService search;
    private final JobService jobs;

    public PublicJobController(final JobSearchService search, final JobService jobs) {
        this.search = search;
        this.jobs   = jobs;
    }

    @GetMapping("/search")
    @Operation(summary = "Geo + full-text search over ACTIVE jobs.")
    public PageResponse<JobSearchHitResponse> search(
            @RequestParam(required = false) final String   keyword,
            @RequestParam                   final Double   latitude,
            @RequestParam                   final Double   longitude,
            @RequestParam(required = false) final Integer  radiusKm,
            @RequestParam(required = false) final JobType  jobType,
            @RequestParam(required = false) final WorkMode workMode,
            @RequestParam(required = false) final BigDecimal salaryMin,
            @RequestParam(required = false) final Integer  page,
            @RequestParam(required = false) final Integer  size) {

        final var req = new JobSearchRequest(keyword, latitude, longitude, radiusKm,
                jobType, workMode, salaryMin, page, size);
        final Page<JobSearchHitResponse> p = search.search(req);
        return PageResponse.of(p);
    }

    @GetMapping("/nearby")
    @Operation(summary = "Convenience alias for /search with no keyword and a default radius.")
    public PageResponse<JobSearchHitResponse> nearby(
            @RequestParam final Double latitude,
            @RequestParam final Double longitude,
            @RequestParam(required = false) final Integer radiusKm,
            @RequestParam(required = false) final Integer page,
            @RequestParam(required = false) final Integer size) {
        final var req = new JobSearchRequest(null, latitude, longitude, radiusKm,
                null, null, null, page, size);
        return PageResponse.of(search.search(req));
    }

    @GetMapping("/{slug}/by-slug")
    @Operation(summary = "Look up a job by slug. Increments the view counter for ACTIVE jobs.")
    public JobResponse bySlug(@PathVariable final String slug) {
        return jobs.bySlugAndCount(slug);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Look up a job by id. Requires authentication.")
    public JobResponse byId(@PathVariable final UUID id) {
        return jobs.byId(id);
    }
}
