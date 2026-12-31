package com.yueguanji.backend.auth;

import java.time.Instant;

public record MiniProgramLoginResponse(String token, Instant expiresAt) {}
