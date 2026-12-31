package com.yueguanji.backend.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record WechatPhoneCodeRequest(
        @NotBlank(message = "手机号授权凭证不能为空。")
        @Size(max = 256, message = "手机号授权凭证无效。")
        String phoneCode) {}
