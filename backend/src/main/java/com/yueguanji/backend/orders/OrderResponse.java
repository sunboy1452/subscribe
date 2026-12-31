package com.yueguanji.backend.orders;

import com.yueguanji.backend.systemconfig.MealPeriod;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record OrderResponse(
        String id,
        String userId,
        String employee,
        String department,
        LocalDate date,
        MealPeriod mealPeriod,
        String pickupTime,
        String note,
        String cancellationNote,
        OrderCancellationSource cancellationSource,
        BigDecimal total,
        CanteenOrderStatus status,
        Instant createdAt,
        List<OrderItemResponse> items,
        boolean canCancel) {
    public static OrderResponse from(CanteenOrder order) {
        return from(order, false);
    }

    public static OrderResponse from(CanteenOrder order, boolean canCancel) {
        return new OrderResponse(order.getId(), order.getUserId(), order.getEmployeeName(), order.getDepartment(),
                order.getDate(), order.getMealPeriod(), order.getPickupTime(), order.getNote(), order.getCancellationNote(), order.getCancellationSource(), order.getTotal(),
                order.getStatus(), order.getCreatedAt(), order.getItems().stream().map(OrderItemResponse::from).toList(), canCancel);
    }
}
