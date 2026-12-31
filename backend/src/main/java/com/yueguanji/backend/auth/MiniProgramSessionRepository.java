package com.yueguanji.backend.auth;

import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MiniProgramSessionRepository extends JpaRepository<MiniProgramSession, String> {
    Optional<MiniProgramSession> findByTokenHashAndRevokedFalseAndExpiresAtAfter(String tokenHash, Instant now);
}
