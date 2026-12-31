package com.yueguanji.backend.products;

import java.math.BigDecimal;
import java.time.Instant;

public record ProductResponse(
        Long id,
        String name,
        String category,
        String description,
        String tag,
        BigDecimal price,
        int stock,
        int sold,
        boolean active,
        String imageUrl,
        Instant updatedAt) {
    public static ProductResponse from(DishProduct product) {
        return new ProductResponse(product.getId(), product.getName(), product.getCategory(), product.getDescription(), product.getTag(), product.getPrice(), product.getStock(), product.getSold(), product.isActive(), product.getImageUrl(), product.getUpdatedAt());
    }
}
