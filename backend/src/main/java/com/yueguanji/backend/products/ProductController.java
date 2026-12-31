package com.yueguanji.backend.products;

import com.yueguanji.backend.auth.AuthService;
import com.yueguanji.backend.common.ApiEnvelope;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/api/products")
public class ProductController {
    private final AuthService authService;
    private final ProductService productService;
    private final ProductImageStorageService imageStorageService;

    public ProductController(AuthService authService, ProductService productService, ProductImageStorageService imageStorageService) {
        this.authService = authService;
        this.productService = productService;
        this.imageStorageService = imageStorageService;
    }

    @PostMapping(value = "/images", consumes = "multipart/form-data")
    public ApiEnvelope<ProductImageUploadResponse> uploadImage(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @RequestParam("file") MultipartFile file) {
        authService.authenticate(authorization);
        String fileName = imageStorageService.store(file);
        String imageUrl = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/api/products/images/")
                .path(fileName)
                .toUriString();
        return ApiEnvelope.of(new ProductImageUploadResponse(imageUrl));
    }

    @GetMapping("/images/{fileName}")
    public ResponseEntity<Resource> getImage(@PathVariable String fileName) {
        Resource image = imageStorageService.load(fileName);
        return ResponseEntity.ok()
                .contentType(imageStorageService.mediaType(fileName))
                .cacheControl(CacheControl.noCache())
                .body(image);
    }

    @DeleteMapping("/images/{fileName}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteUnusedImage(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @PathVariable String fileName) {
        authService.authenticate(authorization);
        productService.deleteImageIfUnused(fileName);
    }

    @GetMapping
    public ApiEnvelope<ProductPageResponse> list(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) Boolean active,
            @RequestParam(required = false) String stockFilter,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize) {
        authService.authenticate(authorization);
        return ApiEnvelope.of(productService.list(keyword, category, active, stockFilter, page, pageSize));
    }

    @GetMapping("/{id}")
    public ApiEnvelope<ProductResponse> get(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @PathVariable long id) {
        authService.authenticate(authorization);
        return ApiEnvelope.of(productService.get(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiEnvelope<ProductResponse> create(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @Valid @RequestBody ProductWriteRequest request) {
        authService.authenticate(authorization);
        return ApiEnvelope.of(productService.create(request));
    }

    @PutMapping("/{id}")
    public ApiEnvelope<ProductResponse> update(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @PathVariable long id,
            @Valid @RequestBody ProductWriteRequest request) {
        authService.authenticate(authorization);
        return ApiEnvelope.of(productService.update(id, request));
    }

    @PatchMapping("/{id}/status")
    public ApiEnvelope<ProductResponse> updateStatus(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @PathVariable long id,
            @Valid @RequestBody ProductStatusRequest request) {
        authService.authenticate(authorization);
        return ApiEnvelope.of(productService.updateStatus(id, request.active()));
    }

    @PatchMapping("/on-shelf")
    public ApiEnvelope<ProductBatchUpdateResponse> onShelfAll(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        authService.authenticate(authorization);
        return ApiEnvelope.of(productService.setAllStatus(true));
    }

    @PatchMapping("/off-shelf")
    public ApiEnvelope<ProductBatchUpdateResponse> offShelfAll(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        authService.authenticate(authorization);
        return ApiEnvelope.of(productService.setAllStatus(false));
    }

    @PatchMapping("/batch/status")
    public ApiEnvelope<ProductBatchUpdateResponse> updateBatchStatus(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @Valid @RequestBody ProductBatchStatusRequest request) {
        authService.authenticate(authorization);
        return ApiEnvelope.of(productService.updateBatchStatus(request.ids(), request.active()));
    }

    @PatchMapping("/batch/stock")
    public ApiEnvelope<ProductBatchUpdateResponse> updateBatchStock(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @Valid @RequestBody ProductBatchStockRequest request) {
        authService.authenticate(authorization);
        return ApiEnvelope.of(productService.updateBatchStock(request.ids(), request.stock()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @PathVariable long id) {
        authService.authenticate(authorization);
        productService.delete(id);
    }
}
