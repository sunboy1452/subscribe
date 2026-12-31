package com.yueguanji.backend.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record WechatCodeLoginRequest(
        @NotBlank(message = "微信登录凭证不能为空。")
        @Size(max = 256, message = "微信登录凭证无效。")
        String code) {}
