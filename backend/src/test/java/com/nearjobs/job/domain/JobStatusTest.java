package com.nearjobs.job.domain;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class JobStatusTest {

    @Test
    void onlyActiveIsSearchable() {
        for (final JobStatus s : JobStatus.values()) {
            if (s == JobStatus.ACTIVE) {
                assertThat(s.isSearchable()).isTrue();
            } else {
                assertThat(s.isSearchable()).as("%s should not be searchable", s).isFalse();
            }
        }
    }

    @Test
    void editableStatesAreDraftPendingPaused() {
        assertThat(JobStatus.DRAFT.isEditableByOwner()).isTrue();
        assertThat(JobStatus.PENDING_REVIEW.isEditableByOwner()).isTrue();
        assertThat(JobStatus.PAUSED.isEditableByOwner()).isTrue();
        assertThat(JobStatus.ACTIVE.isEditableByOwner()).isFalse();
        assertThat(JobStatus.CLOSED.isEditableByOwner()).isFalse();
        assertThat(JobStatus.REJECTED.isEditableByOwner()).isFalse();
    }
}
