package com.nearjobs.admin.dto;

import jakarta.validation.constraints.Size;

/** Body of {@code POST /admin/jobs/{id}/approve|reject}. */
public record JobModerationDecision(
        @Size(max = 2000) String moderationNotes
) {}
