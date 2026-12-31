package com.yueguanji.backend.products;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.util.List;

public record ProductBatchStatusRequest(
        @NotEmpty(message = "请先勾选菜品。") List<@NotNull @Positive Long> ids,
        @NotNull(message = "请选择上架或下架状态。") Boolean active) {}
