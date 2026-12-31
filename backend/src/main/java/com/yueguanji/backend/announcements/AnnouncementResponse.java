package com.yueguanji.backend.announcements;

import java.time.Instant;

public record AnnouncementResponse(
        long id,
        String title,
        String type,
        String content,
        AnnouncementStatus status,
        long reads,
        Instant createdAt,
        Instant updatedAt,
        Instant publishedAt) {
    public static AnnouncementResponse from(Announcement announcement) {
        return new AnnouncementResponse(
                announcement.getId(),
                announcement.getTitle(),
                announcement.getType(),
                announcement.getContent(),
                announcement.getStatus(),
                announcement.getReads(),
                announcement.getCreatedAt(),
                announcement.getUpdatedAt(),
                announcement.getPublishedAt());
    }
}
