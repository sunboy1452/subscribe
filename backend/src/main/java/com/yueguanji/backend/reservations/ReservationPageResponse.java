package com.yueguanji.backend.reservations;

import java.util.List;

public record ReservationPageResponse(List<ReservationResponse> data, Meta meta) {
    public record Meta(
            int page,
            int pageSize,
            long total,
            int totalPages,
            long todayCount,
            long pendingCount,
            long completedCount,
            long cancelledCount,
            long haircutCount,
            long carWashCount,
            List<String> serviceTypes) {}
}
