package com.yueguanji.backend.products;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record ProductWriteRequest(
        @NotBlank(message = "请输入菜品名称。") @Size(max = 80, message = "菜品名称不能超过 80 个字符。") String name,
        @NotBlank(message = "请选择菜品分类。") @Size(max = 32, message = "菜品分类不能超过 32 个字符。") String category,
        @Size(max = 500, message = "菜品描述不能超过 500 个字符。") String description,
        @Size(max = 32, message = "菜品标签不能超过 32 个字符。") String tag,
        @NotNull(message = "请输入菜品价格。") @DecimalMin(value = "0.00", message = "菜品价格不能小于 0。") @Digits(integer = 6, fraction = 2, message = "菜品价格最多保留两位小数。") BigDecimal price,
        @Min(value = 0, message = "库存不能小于 0。") int stock,
        @Size(max = 512, message = "菜品图片地址过长。") String imageUrl,
        Boolean active) {}
