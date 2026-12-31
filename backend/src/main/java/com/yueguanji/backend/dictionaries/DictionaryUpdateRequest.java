package com.yueguanji.backend.dictionaries;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record DictionaryUpdateRequest(
        @NotBlank(message = "请输入字典名称。") @Size(max = 100, message = "字典名称不能超过 100 个字符。") String name,
        @Size(max = 500, message = "说明不能超过 500 个字符。") String description,
        boolean enabled) {}
