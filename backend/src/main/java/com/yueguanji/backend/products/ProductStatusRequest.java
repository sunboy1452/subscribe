package com.yueguanji.backend.products;

import jakarta.validation.constraints.NotNull;

public record ProductStatusRequest(@NotNull(message = "请选择菜品售卖状态。") Boolean active) {}
