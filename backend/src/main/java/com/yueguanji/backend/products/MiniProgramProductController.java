package com.yueguanji.backend.products;

import com.yueguanji.backend.auth.MiniProgramAuthService;
import com.yueguanji.backend.common.ApiEnvelope;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/mini/products")
public class MiniProgramProductController {
    private final MiniProgramAuthService authService;
    private final ProductService productService;
    private final DishLikeService dishLikeService;

    public MiniProgramProductController(MiniProgramAuthService authService, ProductService productService, DishLikeService dishLikeService) {
        this.authService = authService;
        this.productService = productService;
        this.dishLikeService = dishLikeService;
    }

    @GetMapping
    public ApiEnvelope<List<MiniProgramProductResponse>> listActive(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        String userId = authService.currentUser(authorization).id();
        List<ProductResponse> products = productService.listActive();
        Map<Long, DishLikeState> states = dishLikeService.statesFor(userId, products.stream().map(ProductResponse::id).toList());
        return ApiEnvelope.of(products.stream()
                .map(product -> MiniProgramProductResponse.from(product, states.get(product.id())))
                .toList());
    }

    @PutMapping("/{productId}/like")
    public ApiEnvelope<DishLikeState> like(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @PathVariable long productId) {
        return ApiEnvelope.of(dishLikeService.like(authService.currentUser(authorization).id(), productId));
    }

    @DeleteMapping("/{productId}/like")
    public ApiEnvelope<DishLikeState> unlike(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @PathVariable long productId) {
        return ApiEnvelope.of(dishLikeService.unlike(authService.currentUser(authorization).id(), productId));
    }
}
