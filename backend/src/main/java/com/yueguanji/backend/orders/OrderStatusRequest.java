package com.yueguanji.backend.orders;

import jakarta.validation.constraints.NotNull;

public record OrderStatusRequest(@NotNull(message = "请选择订单状态。") CanteenOrderStatus status) {}
