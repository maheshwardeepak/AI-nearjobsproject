package com.nearjobs.job.dto;

import com.nearjobs.job.domain.JobType;
import com.nearjobs.job.domain.WorkMode;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/** Query parameters for {@code GET /jobs/search}. */
public record JobSearchRequest(
        @Size(max = 200)                                       String keyword,
        @DecimalMin("-90") @DecimalMax("90")                   Double latitude,
        @DecimalMin("-180") @DecimalMax("180")                 Double longitude,
        @Min(1)                                                Integer radiusKm,
        JobType                                                jobType,
        WorkMode                                               workMode,
        @DecimalMin("0")                                       BigDecimal salaryMin,
        @Min(0)                                                Integer page,
        @Min(1)                                                Integer size
) {
    public int safePage() { return page == null ? 0 : page; }
    public int safeSize() { return size == null ? 20 : Math.min(size, 100); }
}
