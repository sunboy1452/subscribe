package com.yueguanji.backend.announcements;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "announcements")
public class Announcement {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String title;

    @Column(nullable = false, length = 32)
    private String type;

    @Column(nullable = false, columnDefinition = "MEDIUMTEXT")
    private String content;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private AnnouncementStatus status;

    @Column(name = "read_count", nullable = false)
    private long reads;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "published_at")
    private Instant publishedAt;

    protected Announcement() {}

    public Announcement(String title, String type, String content, AnnouncementStatus status) {
        this.title = title;
        this.type = type;
        this.content = content;
        this.status = status;
        this.reads = 0;
        if (status == AnnouncementStatus.PUBLISHED) this.publishedAt = Instant.now();
    }

    public void update(String title, String type, String content) {
        this.title = title;
        this.type = type;
        this.content = content;
        this.updatedAt = Instant.now();
    }

    public void updateStatus(AnnouncementStatus status) {
        if (status == AnnouncementStatus.PUBLISHED && this.status != AnnouncementStatus.PUBLISHED) {
            this.publishedAt = Instant.now();
        }
        this.status = status;
        this.updatedAt = Instant.now();
    }

    @PrePersist
    void beforeInsert() {
        Instant now = Instant.now();
        if (createdAt == null) createdAt = now;
        if (updatedAt == null) updatedAt = now;
    }

    @PreUpdate
    void beforeUpdate() {
        updatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public String getType() { return type; }
    public String getContent() { return content; }
    public AnnouncementStatus getStatus() { return status; }
    public long getReads() { return reads; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public Instant getPublishedAt() { return publishedAt; }
}
