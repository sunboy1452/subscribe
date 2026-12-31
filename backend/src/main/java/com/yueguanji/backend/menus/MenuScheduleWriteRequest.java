package com.yueguanji.backend.menus;

import jakarta.validation.constraints.NotNull;
import java.util.List;

public record MenuScheduleWriteRequest(@NotNull(message = "请提供菜单菜品列表。") List<Long> productIds) {}
