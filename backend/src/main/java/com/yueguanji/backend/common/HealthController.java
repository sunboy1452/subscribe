package com.yueguanji.backend.common;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/health")
public class HealthController {
    @GetMapping
    public ApiEnvelope<HealthResponse> health() {
        return ApiEnvelope.of(new HealthResponse("ok"));
    }

    public record HealthResponse(String status) {}
}
