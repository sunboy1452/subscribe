package com.yueguanji.backend.auth;

import com.yueguanji.backend.common.ApiEnvelope;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public ApiEnvelope<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return ApiEnvelope.of(authService.login(request.username(), request.password()));
    }

    @GetMapping("/me")
    public ApiEnvelope<AdminIdentity> me(@RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        return ApiEnvelope.of(authService.authenticate(authorization));
    }

    @PostMapping("/logout")
    public ApiEnvelope<LogoutResponse> logout(@RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        authService.logout(authorization);
        return ApiEnvelope.of(new LogoutResponse(true));
    }

    public record LogoutResponse(boolean success) {}
}
