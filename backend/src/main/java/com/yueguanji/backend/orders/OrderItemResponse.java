package com.yueguanji.backend.orders;

import java.math.BigDecimal;

public record OrderItemResponse(Long id, Long productId, String name, BigDecimal price, int quantity) {
    public static OrderItemResponse from(CanteenOrderItem item) {
        return new OrderItemResponse(item.getId(), item.getProductId(), item.getName(), item.getPrice(), item.getQuantity());
    }
}
