package com.yueguanji.backend.auth;

import java.time.Instant;

public record LoginResponse(String token, Instant expiresAt, AdminIdentity user) {}
