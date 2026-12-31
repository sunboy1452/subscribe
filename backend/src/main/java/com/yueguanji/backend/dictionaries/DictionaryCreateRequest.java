package com.yueguanji.backend.dictionaries;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record DictionaryCreateRequest(
        @NotBlank(message = "请输入字典编码。")
        @Pattern(regexp = "^[A-Za-z][A-Za-z0-9_.-]{1,79}$", message = "编码需以字母开头，并由 2 至 80 位字母、数字、点、下划线或短横线组成。")
        String code,
        @NotBlank(message = "请输入字典名称。") @Size(max = 100, message = "字典名称不能超过 100 个字符。") String name,
        @Size(max = 500, message = "说明不能超过 500 个字符。") String description,
        boolean enabled) {}
