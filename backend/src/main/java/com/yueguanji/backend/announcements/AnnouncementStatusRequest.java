package com.yueguanji.backend.announcements;

import jakarta.validation.constraints.NotNull;

public record AnnouncementStatusRequest(
        @NotNull(message = "请选择公告状态。") AnnouncementStatus status) {}
