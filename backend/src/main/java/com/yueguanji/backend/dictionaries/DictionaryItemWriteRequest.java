package com.yueguanji.backend.dictionaries;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record DictionaryItemWriteRequest(
        @NotBlank(message = "请输入显示名称。") @Size(max = 100, message = "显示名称不能超过 100 个字符。") String label,
        @NotBlank(message = "请输入字典键值。") @Size(max = 160, message = "字典键值不能超过 160 个字符。") String value,
        @Min(value = 0, message = "排序值不能小于 0。") int sortOrder,
        boolean enabled,
        @Size(max = 500, message = "说明不能超过 500 个字符。") String description) {}
