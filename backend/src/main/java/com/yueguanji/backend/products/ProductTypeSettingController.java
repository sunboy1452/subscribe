package com.yueguanji.backend.products;

import com.yueguanji.backend.auth.AuthService;
import com.yueguanji.backend.common.ApiEnvelope;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/system-config/product-types")
public class ProductTypeSettingController {
    private final AuthService authService;
    private final ProductTypeSettingService service;

    public ProductTypeSettingController(AuthService authService, ProductTypeSettingService service) {
        this.authService = authService;
        this.service = service;
    }

    @GetMapping
    public ApiEnvelope<List<ProductTypeSettingResponse>> list(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        authService.authenticate(authorization);
        return ApiEnvelope.of(service.list());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiEnvelope<ProductTypeSettingResponse> create(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @Valid @RequestBody ProductTypeNameRequest request) {
        authService.authenticate(authorization);
        return ApiEnvelope.of(service.create(request));
    }

    @PatchMapping("/{name}/image")
    public ApiEnvelope<ProductTypeSettingResponse> updateImage(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @PathVariable String name,
            @RequestBody ProductTypeImageRequest request) {
        authService.authenticate(authorization);
        return ApiEnvelope.of(service.updateImage(name, request));
    }

    @DeleteMapping("/{name}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @PathVariable String name) {
        authService.authenticate(authorization);
        service.delete(name);
    }
}
