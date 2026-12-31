package com.yueguanji.backend.orders;

import java.math.BigDecimal;
import java.util.List;

public record OrderPageResponse(List<OrderResponse> data, Meta meta) {
    public record Meta(
            int page,
            int pageSize,
            long total,
            int totalPages,
            long todayCount,
            long pendingCount,
            long preparingCount,
            long readyCount,
            BigDecimal todayRevenue) {}
}
