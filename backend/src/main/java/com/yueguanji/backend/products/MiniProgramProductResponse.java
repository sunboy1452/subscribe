package com.yueguanji.backend.products;

import java.math.BigDecimal;
import java.time.Instant;

public record MiniProgramProductResponse(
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
        Instant updatedAt,
        long likeCount,
        boolean likedByCurrentUser) {
    public static MiniProgramProductResponse from(ProductResponse product, DishLikeState likeState) {
        return new MiniProgramProductResponse(
                product.id(), product.name(), product.category(), product.description(), product.tag(),
                product.price(), product.stock(), product.sold(), product.active(), product.imageUrl(),
                product.updatedAt(), likeState.likeCount(), likeState.liked());
    }
}
