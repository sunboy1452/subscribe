package com.yueguanji.backend.auth;

import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AdminSessionRepository extends JpaRepository<AdminSession, String> {
    Optional<AdminSession> findByTokenHashAndRevokedFalseAndExpiresAtAfter(String tokenHash, Instant now);
}
