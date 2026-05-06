package com.nearjobs.auth.dto;

import com.nearjobs.user.dto.UserResponse;

/** Token-pair response returned by login / OTP-verify / refresh endpoints. */
public record AuthTokens(
        String        accessToken,
        String        refreshToken,
        long          expiresInSeconds,
        UserResponse  user
) {}
