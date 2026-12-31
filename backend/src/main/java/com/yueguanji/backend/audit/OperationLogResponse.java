package com.yueguanji.backend.audit;

import java.time.Instant;

public record OperationLogResponse(
        String id,
        String method,
        String path,
        int statusCode,
        long durationMs,
        String actorId,
        String actorName,
        String userType,
        String requestInfo,
        String ipAddress,
        String userAgent,
        Instant createdAt) {
    public static OperationLogResponse from(OperationLog log) {
        return new OperationLogResponse(log.getId(), log.getMethod(), log.getPath(), log.getStatusCode(), log.getDurationMs(), log.getActorId(), log.getActorName(), log.getUserType(), log.getRequestInfo(), log.getIpAddress(), log.getUserAgent(), log.getCreatedAt());
    }
}
