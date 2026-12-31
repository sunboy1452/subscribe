package com.yueguanji.backend.announcements;

import java.util.List;

public record AnnouncementPageResponse(List<AnnouncementResponse> data, Meta meta) {
    public record Meta(
            int page,
            int pageSize,
            long total,
            int totalPages,
            long published,
            long offline,
            long drafts) {}
}
