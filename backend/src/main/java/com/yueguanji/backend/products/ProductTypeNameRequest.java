package com.yueguanji.backend.products;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ProductTypeNameRequest(
        @NotBlank(message = "请输入菜品类型名称。")
        @Size(max = 32, message = "菜品类型名称不能超过 32 个字符。") String name) {}
