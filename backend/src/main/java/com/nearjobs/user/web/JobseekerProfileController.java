package com.nearjobs.user.web;

import com.nearjobs.common.security.CurrentUser;
import com.nearjobs.user.dto.JobseekerProfileRequest;
import com.nearjobs.user.dto.JobseekerProfileResponse;
import com.nearjobs.user.service.JobseekerProfileService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("${nearjobs.api.base-path}/jobseekers/me")
@Tag(name = "Jobseeker profile", description = "Profile CRUD for jobseekers.")
@SecurityRequirement(name = "bearerAuth")
@PreAuthorize("hasRole('JOBSEEKER')")
public class JobseekerProfileController {

    private final JobseekerProfileService profiles;
    private final CurrentUser currentUser;

    public JobseekerProfileController(final JobseekerProfileService profiles, final CurrentUser currentUser) {
        this.profiles = profiles;
        this.currentUser = currentUser;
    }

    @GetMapping("/profile")
    @Operation(summary = "Return the calling jobseeker's profile.")
    public JobseekerProfileResponse me() {
        return profiles.me(currentUser.requireId());
    }

    @PutMapping("/profile")
    @Operation(summary = "Create or replace the calling jobseeker's profile.")
    public JobseekerProfileResponse upsert(@Valid @RequestBody final JobseekerProfileRequest req) {
        return profiles.upsert(currentUser.requireId(), req);
    }
}
