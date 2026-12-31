package com.yueguanji.backend.products;

import java.util.List;

public record ProductPageResponse(List<ProductResponse> data, Meta meta) {
    public record Meta(int page, int pageSize, long total, int totalPages, long totalCount, long activeCount, long lowStockCount, long soldCount) {}
}
