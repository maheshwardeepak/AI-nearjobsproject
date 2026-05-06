package com.nearjobs.admin.web;

import com.nearjobs.admin.dto.AdminUserUpdate;
import com.nearjobs.admin.service.AdminUserService;
import com.nearjobs.common.web.PageResponse;
import com.nearjobs.user.domain.UserRole;
import com.nearjobs.user.domain.UserStatus;
import com.nearjobs.user.dto.UserResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("${nearjobs.api.base-path}/admin/users")
@Tag(name = "Admin · users", description = "Moderate user accounts.")
@SecurityRequirement(name = "bearerAuth")
@PreAuthorize("hasRole('ADMIN')")
public class AdminUserController {

    private final AdminUserService service;

    public AdminUserController(final AdminUserService service) { this.service = service; }

    @GetMapping
    @Operation(summary = "List/search users with optional role and status filters.")
    public PageResponse<UserResponse> list(
            @RequestParam(required = false) final UserRole role,
            @RequestParam(required = false) final UserStatus status,
            @RequestParam(required = false) final String q,
            @RequestParam(defaultValue = "0")  final int page,
            @RequestParam(defaultValue = "20") final int size) {
        return PageResponse.of(service.list(role, status, q, page, size));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Read a user by id (full unredacted projection).")
    public UserResponse byId(@PathVariable final UUID id) {
        return service.byId(id);
    }

    @PatchMapping("/{id}")
    @Operation(summary = "Mutate status / role / verification flags. Reason is recorded in the audit trail.")
    public UserResponse update(@PathVariable final UUID id,
                               @Valid @RequestBody final AdminUserUpdate body) {
        return service.update(id, body);
    }

    @PostMapping("/{id}/suspend")
    @Operation(summary = "Convenience: suspend an account.")
    public UserResponse suspend(@PathVariable final UUID id,
                                @RequestParam(required = false) final String reason) {
        return service.update(id, new AdminUserUpdate(UserStatus.SUSPENDED, null, null, null, reason));
    }

    @PostMapping("/{id}/reactivate")
    @Operation(summary = "Convenience: reactivate a SUSPENDED account.")
    public UserResponse reactivate(@PathVariable final UUID id,
                                   @RequestParam(required = false) final String reason) {
        return service.update(id, new AdminUserUpdate(UserStatus.ACTIVE, null, null, null, reason));
    }
}
