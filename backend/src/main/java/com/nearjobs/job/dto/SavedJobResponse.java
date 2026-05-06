package com.nearjobs.job.dto;

import com.nearjobs.job.domain.SavedJob;

import java.time.OffsetDateTime;
import java.util.UUID;

/** Compact representation of a saved-jobs entry, embedding the underlying job. */
public record SavedJobResponse(
        UUID            id,
        UUID            jobseekerId,
        OffsetDateTime  savedAt,
        JobResponse     job
) {
    public static SavedJobResponse from(final SavedJob s) {
        return new SavedJobResponse(
                s.getId(),
                s.getJobseeker() == null ? null : s.getJobseeker().getId(),
                s.getSavedAt(),
                s.getJob() == null ? null : JobResponse.from(s.getJob()));
    }
}
