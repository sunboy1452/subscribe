package com.yueguanji.backend.audit;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "operation_logs")
public class OperationLog {
    @Id
    @Column(length = 36)
    private String id;

    @Column(nullable = false, length = 10)
    private String method;

    @Column(nullable = false, length = 512)
    private String path;

    @Column(name = "status_code", nullable = false)
    private int statusCode;

    @Column(name = "duration_ms", nullable = false)
    private long durationMs;

    @Column(name = "actor_id", length = 36)
    private String actorId;

    @Column(name = "actor_name", length = 100)
    private String actorName;

    @Column(name = "user_type", length = 32)
    private String userType;

    @Column(name = "request_info", columnDefinition = "text")
    private String requestInfo;

    @Column(name = "ip_address", nullable = false, length = 64)
    private String ipAddress;

    @Column(name = "user_agent", length = 512)
    private String userAgent;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected OperationLog() {}

    public OperationLog(String method, String path, int statusCode, long durationMs, String actorId, String actorName, String userType, String requestInfo, String ipAddress, String userAgent) {
        this.id = java.util.UUID.randomUUID().toString();
        this.method = method;
        this.path = path;
        this.statusCode = statusCode;
        this.durationMs = durationMs;
        this.actorId = actorId;
        this.actorName = actorName;
        this.userType = userType;
        this.requestInfo = requestInfo;
        this.ipAddress = ipAddress;
        this.userAgent = userAgent;
        this.createdAt = Instant.now();
    }

    public String getId() { return id; }
    public String getMethod() { return method; }
    public String getPath() { return path; }
    public int getStatusCode() { return statusCode; }
    public long getDurationMs() { return durationMs; }
    public String getActorId() { return actorId; }
    public String getActorName() { return actorName; }
    public String getUserType() { return userType; }
    public String getRequestInfo() { return requestInfo; }
    public String getIpAddress() { return ipAddress; }
    public String getUserAgent() { return userAgent; }
    public Instant getCreatedAt() { return createdAt; }
}
