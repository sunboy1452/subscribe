package com.yueguanji.backend.orders;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AdminOrderCancellationRequest(
        @NotBlank(message = "请填写取消备注。")
        @Size(max = 500, message = "取消备注不能超过 500 个字符。")
        String note) {}
