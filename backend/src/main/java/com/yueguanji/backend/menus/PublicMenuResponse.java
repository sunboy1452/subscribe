package com.yueguanji.backend.menus;

import com.yueguanji.backend.products.ProductResponse;
import com.yueguanji.backend.systemconfig.MenuSaleMode;
import com.yueguanji.backend.systemconfig.MealPeriod;
import java.time.LocalDate;
import java.util.List;

public record PublicMenuResponse(MenuSaleMode mode, LocalDate date, String saleDayKey, MealPeriod mealPeriod, boolean published, List<ProductResponse> items) {}
