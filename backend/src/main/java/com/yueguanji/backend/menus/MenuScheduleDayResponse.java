package com.yueguanji.backend.menus;

import java.time.Instant;
import java.util.List;
import com.yueguanji.backend.systemconfig.MealPeriod;

public record MenuScheduleDayResponse(
        String saleDayKey,
        MealPeriod mealPeriod,
        MenuScheduleStatus status,
        Instant updatedAt,
        Instant publishedAt,
        List<MenuScheduleProductResponse> items) {}
