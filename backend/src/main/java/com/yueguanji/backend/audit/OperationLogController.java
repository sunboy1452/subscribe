package com.yueguanji.backend.audit;

import com.yueguanji.backend.auth.AuthService;
import com.yueguanji.backend.common.ApiEnvelope;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/operation-logs")
public class OperationLogController {
    private final AuthService authService;
    private final OperationLogService logService;

    public OperationLogController(AuthService authService, OperationLogService logService) {
        this.authService = authService;
        this.logService = logService;
    }

    @GetMapping
    public ApiEnvelope<OperationLogPageResponse> list(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String method,
            @RequestParam(required = false) Boolean success,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize) {
        authService.authenticate(authorization);
        return ApiEnvelope.of(logService.list(keyword, method, success, page, pageSize));
    }
}
