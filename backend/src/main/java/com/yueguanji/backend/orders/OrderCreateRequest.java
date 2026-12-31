package com.yueguanji.backend.orders;

import com.yueguanji.backend.systemconfig.MealPeriod;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;

public record OrderCreateRequest(
        @NotBlank(message = "订单请求标识无效。") @Size(max = 64, message = "订单请求标识无效。") String clientRequestId,
        @NotNull(message = "请选择取餐日期。") LocalDate date,
        @NotNull(message = "请选择取餐餐次。") MealPeriod mealPeriod,
        @NotBlank(message = "请选择取餐时间。") @Size(max = 40, message = "取餐时间无效。") String pickupTime,
        @Size(max = 500, message = "订单备注不能超过 500 个字符。") String note,
        @NotEmpty(message = "请先选择菜品。") @Size(max = 50, message = "单笔订单菜品不能超过 50 道。") List<@NotNull @Valid OrderItemRequest> items) {}
