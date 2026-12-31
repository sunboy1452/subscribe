package com.yueguanji.backend.auth;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "admin_sessions")
public class AdminSession {
    @Id
    @Column(length = 64)
    private String tokenHash;

    // The legacy admin_id column now stores an employee_users id. The old FK is removed at startup.
    @Column(name = "admin_id", nullable = false, length = 36)
    private String userId;

    @Column(nullable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant expiresAt;

    @Column(nullable = false)
    private boolean revoked;

    protected AdminSession() {}

    public AdminSession(String tokenHash, String userId, Instant createdAt, Instant expiresAt) {
        this.tokenHash = tokenHash;
        this.userId = userId;
        this.createdAt = createdAt;
        this.expiresAt = expiresAt;
        this.revoked = false;
    }

    public String getUserId() { return userId; }
    public void revoke() { this.revoked = true; }
}
