package com.nearjobs.user.web;

import com.nearjobs.common.security.CurrentUser;
import com.nearjobs.common.web.ApiResponse;
import com.nearjobs.user.dto.UpdateUserRequest;
import com.nearjobs.user.dto.UserResponse;
import com.nearjobs.user.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("${nearjobs.api.base-path}/users")
@Tag(name = "Users", description = "Account-level read/update for the calling user.")
@SecurityRequirement(name = "bearerAuth")
public class UserController {

    private final UserService userService;
    private final CurrentUser currentUser;

    public UserController(final UserService userService, final CurrentUser currentUser) {
        this.userService = userService;
        this.currentUser = currentUser;
    }

    @GetMapping("/me")
    @Operation(summary = "Return the authenticated user's account.")
    public UserResponse me() {
        return userService.me(currentUser.requireId());
    }

    @PatchMapping("/me")
    @Operation(summary = "Update the authenticated user's account (name, email, locale).")
    public UserResponse updateMe(@Valid @RequestBody final UpdateUserRequest req) {
        return userService.update(currentUser.requireId(), req);
    }

    @DeleteMapping("/me")
    @Operation(summary = "Soft-delete the authenticated user's account (PII anonymised).")
    public ApiResponse<Void> deleteMe() {
        userService.deleteSelf(currentUser.requireId());
        return ApiResponse.message("Account deleted");
    }

    @GetMapping("/{id}")
    @Operation(summary = "Return a redacted public projection of a user by id.")
    public UserResponse publicById(@PathVariable("id") final UUID id) {
        return userService.findById(id);
    }
}
