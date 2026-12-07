package com.bluemoon.bluemoon_backend.dto.auth;

import java.time.Instant;

import com.bluemoon.bluemoon_backend.dto.useraccount.UserAccountResponse;

public record LoginResponse(
    String token,
    Instant expiresAt,
    UserAccountResponse user
) {}
