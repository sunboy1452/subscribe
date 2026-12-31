package com.yueguanji.backend.products;

import com.yueguanji.backend.auth.MiniProgramAuthService;
import com.yueguanji.backend.common.ApiEnvelope;
import java.util.List;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/mini/product-types")
public class MiniProgramProductTypeController {
    private final MiniProgramAuthService authService;
    private final ProductTypeSettingService productTypeSettingService;

    public MiniProgramProductTypeController(
            MiniProgramAuthService authService,
            ProductTypeSettingService productTypeSettingService) {
        this.authService = authService;
        this.productTypeSettingService = productTypeSettingService;
    }

    @GetMapping
    public ApiEnvelope<List<ProductTypeSettingResponse>> list(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        authService.currentUser(authorization);
        return ApiEnvelope.of(productTypeSettingService.list());
    }
}
