package com.nearjobs.user.web;

import com.nearjobs.common.security.CurrentUser;
import com.nearjobs.user.dto.EmployerProfileRequest;
import com.nearjobs.user.dto.EmployerProfileResponse;
import com.nearjobs.user.service.EmployerProfileService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("${nearjobs.api.base-path}/employers")
@Tag(name = "Employer profile", description = "Profile CRUD for employers.")
public class EmployerProfileController {

    private final EmployerProfileService profiles;
    private final CurrentUser currentUser;

    public EmployerProfileController(final EmployerProfileService profiles, final CurrentUser currentUser) {
        this.profiles = profiles;
        this.currentUser = currentUser;
    }

    @GetMapping("/me/profile")
    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("hasRole('EMPLOYER')")
    @Operation(summary = "Return the calling employer's profile.")
    public EmployerProfileResponse me() {
        return profiles.me(currentUser.requireId());
    }

    @PutMapping("/me/profile")
    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("hasRole('EMPLOYER')")
    @Operation(summary = "Create or replace the calling employer's profile.")
    public EmployerProfileResponse upsert(@Valid @RequestBody final EmployerProfileRequest req) {
        return profiles.upsert(currentUser.requireId(), req);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Public read-only employer profile lookup.")
    public EmployerProfileResponse publicById(@PathVariable("id") final UUID id) {
        return profiles.byId(id);
    }
}
