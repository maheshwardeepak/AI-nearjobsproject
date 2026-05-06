package com.nearjobs.auth.web;

import com.nearjobs.auth.dto.AuthTokens;
import com.nearjobs.auth.dto.LoginRequest;
import com.nearjobs.auth.dto.OtpRequest;
import com.nearjobs.auth.dto.OtpVerify;
import com.nearjobs.auth.dto.RefreshRequest;
import com.nearjobs.auth.dto.RegisterRequest;
import com.nearjobs.auth.otp.OtpService;
import com.nearjobs.auth.service.AuthService;
import com.nearjobs.common.security.CurrentUser;
import com.nearjobs.common.web.ApiResponse;
import com.nearjobs.user.dto.UserResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;

/** Authentication endpoints. All paths are public; downstream filters enforce auth elsewhere. */
@RestController
@RequestMapping("${nearjobs.api.base-path}/auth")
@Tag(name = "Authentication", description = "OTP, register, login, refresh, logout.")
public class AuthController {

    private final AuthService auth;
    private final CurrentUser currentUser;

    public AuthController(final AuthService auth, final CurrentUser currentUser) {
        this.auth = auth;
        this.currentUser = currentUser;
    }

    @PostMapping("/otp/request")
    @Operation(summary = "Send a one-time password to the supplied phone or email.")
    public ResponseEntity<ApiResponse<Map<String, Object>>> requestOtp(
            @Valid @RequestBody final OtpRequest req,
            final HttpServletRequest http) {
        final OtpService.IssuedOtp out = auth.requestOtp(req, http.getRemoteAddr());
        final Map<String, Object> body = new LinkedHashMap<>();
        body.put("target",            mask(out.target()));
        body.put("expiresInSeconds",  out.expiresInSeconds());
        body.put("maxAttempts",       out.maxAttempts());
        return ResponseEntity.accepted().body(ApiResponse.ok(body, "OTP sent"));
    }

    @PostMapping("/otp/verify")
    @Operation(summary = "Verify an OTP and exchange it for an access + refresh token pair.")
    public ResponseEntity<AuthTokens> verifyOtp(
            @Valid @RequestBody final OtpVerify req,
            final HttpServletRequest http) {
        final AuthTokens tokens = auth.verifyOtp(req, http.getHeader("User-Agent"), http.getRemoteAddr());
        return ResponseEntity.ok(tokens);
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a new jobseeker or employer account.")
    public AuthTokens register(@Valid @RequestBody final RegisterRequest req,
                               final HttpServletRequest http) {
        return auth.register(req, http.getHeader("User-Agent"), http.getRemoteAddr());
    }

    @PostMapping("/login")
    @Operation(summary = "Password-fallback sign-in. OTP is preferred.")
    public AuthTokens login(@Valid @RequestBody final LoginRequest req,
                            final HttpServletRequest http) {
        return auth.login(req, http.getHeader("User-Agent"), http.getRemoteAddr());
    }

    @PostMapping("/refresh")
    @Operation(summary = "Exchange a valid refresh token for a fresh token pair (rotation).")
    public AuthTokens refresh(@Valid @RequestBody final RefreshRequest req,
                              final HttpServletRequest http) {
        return auth.refresh(req.refreshToken(), http.getHeader("User-Agent"), http.getRemoteAddr());
    }

    @PostMapping("/logout")
    @Operation(summary = "Revoke the supplied refresh token.")
    public ResponseEntity<ApiResponse<Void>> logout(@RequestBody(required = false) final RefreshRequest req) {
        auth.logout(req == null ? null : req.refreshToken());
        return ResponseEntity.ok(ApiResponse.message("Signed out"));
    }

    @GetMapping("/me")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Return the authenticated user's profile.")
    public UserResponse me() {
        return auth.currentUserResponse(currentUser.requireId());
    }

    /** Masks all but the last 2 characters of an OTP target so logs / responses don't leak it. */
    private static String mask(final String target) {
        if (target == null || target.length() < 4) return "***";
        final int show = Math.min(2, target.length() / 4);
        return "*".repeat(target.length() - show) + target.substring(target.length() - show);
    }
}
