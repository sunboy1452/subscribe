package com.yueguanji.backend.auth;

import com.yueguanji.backend.common.ApiEnvelope;
import com.yueguanji.backend.users.MiniProgramUserInfo;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/mini")
public class MiniProgramAuthController {
    private final MiniProgramAuthService authService;

    public MiniProgramAuthController(MiniProgramAuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/auth/wechat")
    public ApiEnvelope<MiniProgramLoginResponse> loginWithWechat(@Valid @RequestBody WechatCodeLoginRequest request) {
        return ApiEnvelope.of(authService.loginWithWechatCode(request.code()));
    }

    @PostMapping("/auth/phone")
    public ApiEnvelope<MiniProgramUserInfo> updatePhone(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @Valid @RequestBody WechatPhoneCodeRequest request) {
        return ApiEnvelope.of(authService.updateCurrentPhone(authorization, request.phoneCode()));
    }

    @GetMapping("/users/me")
    public ApiEnvelope<MiniProgramUserInfo> currentUser(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        return ApiEnvelope.of(authService.currentUser(authorization));
    }

    @PostMapping("/auth/logout")
    public ApiEnvelope<LogoutResponse> logout(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        authService.logout(authorization);
        return ApiEnvelope.of(new LogoutResponse(true));
    }

    public record LogoutResponse(boolean success) {}
}
