package com.yueguanji.backend.announcements;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AnnouncementWriteRequest(
        @NotBlank(message = "请输入公告标题。")
        @Size(max = 120, message = "公告标题不能超过 120 个字符。") String title,
        @NotBlank(message = "请选择公告类型。")
        @Size(max = 32, message = "公告类型不能超过 32 个字符。") String type,
        @NotBlank(message = "请输入公告内容。")
        @Size(max = 20000, message = "公告内容不能超过 20000 个字符。") String content,
        @NotNull(message = "请选择公告状态。") AnnouncementStatus status) {}
