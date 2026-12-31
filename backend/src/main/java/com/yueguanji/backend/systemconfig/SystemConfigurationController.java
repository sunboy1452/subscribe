package com.yueguanji.backend.systemconfig;

import com.yueguanji.backend.auth.AuthService;
import com.yueguanji.backend.common.ApiEnvelope;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/system-config")
public class SystemConfigurationController {
    private final AuthService authService;
    private final SystemConfigurationService configurationService;

    public SystemConfigurationController(AuthService authService, SystemConfigurationService configurationService) {
        this.authService = authService;
        this.configurationService = configurationService;
    }

    @GetMapping
    public ApiEnvelope<SystemConfigurationResponse> get(@RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        authService.authenticate(authorization);
        return ApiEnvelope.of(configurationService.get());
    }

    @PutMapping
    public ApiEnvelope<SystemConfigurationResponse> update(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @Valid @RequestBody SystemConfigurationRequest request) {
        authService.authenticate(authorization);
        return ApiEnvelope.of(configurationService.update(request));
    }

    @GetMapping("/public")
    public ApiEnvelope<SystemConfigurationResponse> getPublic() {
        return ApiEnvelope.of(configurationService.get());
    }
}
