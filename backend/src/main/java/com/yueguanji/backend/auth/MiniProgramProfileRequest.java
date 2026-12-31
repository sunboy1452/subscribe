package com.yueguanji.backend.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record MiniProgramProfileRequest(
        @NotBlank(message = "请输入微信昵称。")
        @Size(max = 80, message = "微信昵称不能超过 80 个字符。")
        String nickname) {}
