package com.yueguanji.backend.orders;

import com.yueguanji.backend.auth.AuthService;
import com.yueguanji.backend.common.ApiEnvelope;
import jakarta.validation.Valid;
import java.time.LocalDate;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/orders")
public class OrderController {
    private final AuthService authService;
    private final OrderService orderService;

    public OrderController(AuthService authService, OrderService orderService) {
        this.authService = authService;
        this.orderService = orderService;
    }

    @GetMapping
    public ApiEnvelope<OrderPageResponse> list(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) CanteenOrderStatus status,
            @RequestParam(required = false) LocalDate date,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize) {
        authService.authenticate(authorization);
        return ApiEnvelope.of(orderService.list(keyword, status, date, page, pageSize));
    }

    @PutMapping("/{id}/status")
    public ApiEnvelope<OrderResponse> updateStatus(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @PathVariable String id,
            @Valid @RequestBody OrderStatusRequest request) {
        authService.authenticate(authorization);
        return ApiEnvelope.of(orderService.updateStatus(id, request.status()));
    }

    @PutMapping("/{id}/cancel")
    public ApiEnvelope<OrderResponse> cancel(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @PathVariable String id,
            @Valid @RequestBody AdminOrderCancellationRequest request) {
        authService.authenticate(authorization);
        return ApiEnvelope.of(orderService.cancelByAdmin(id, request.note()));
    }
}
