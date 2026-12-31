package com.yueguanji.backend.products;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.util.List;

public record ProductBatchStockRequest(
        @NotEmpty(message = "请先勾选菜品。") List<@NotNull @Positive Long> ids,
        @Min(value = 0, message = "库存不能小于 0。") int stock) {}
