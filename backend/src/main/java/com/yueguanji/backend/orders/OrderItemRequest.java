package com.yueguanji.backend.orders;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record OrderItemRequest(
        @NotNull(message = "订单中包含无效菜品。") Long productId,
        @Min(value = 1, message = "每道菜至少选择 1 份。") @Max(value = 100, message = "每道菜单次最多选择 100 份。") int quantity) {}
