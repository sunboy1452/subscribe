package com.yueguanji.backend.orders;

import com.yueguanji.backend.auth.MiniProgramAuthService;
import com.yueguanji.backend.common.ApiEnvelope;
import com.yueguanji.backend.common.ApiException;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import com.yueguanji.backend.users.MiniProgramUserInfo;
import com.yueguanji.backend.users.UserType;

@RestController
@RequestMapping("/api/mini/orders")
public class MiniProgramOrderController {
    private final MiniProgramAuthService authService;
    private final OrderService orderService;

    public MiniProgramOrderController(MiniProgramAuthService authService, OrderService orderService) {
        this.authService = authService;
        this.orderService = orderService;
    }

    @GetMapping
    public ApiEnvelope<List<OrderResponse>> listMine(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        return ApiEnvelope.of(orderService.listMine(authService.currentUser(authorization).id()));
    }

    @GetMapping("/workbench")
    public ApiEnvelope<List<OrderResponse>> listWorkbench(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        requireOrderingStaff(authService.currentUser(authorization));
        return ApiEnvelope.of(orderService.listWorkbench());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiEnvelope<OrderResponse> create(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @Valid @RequestBody OrderCreateRequest request) {
        return ApiEnvelope.of(orderService.create(authService.currentUser(authorization), request));
    }

    @PutMapping("/{id}/cancel")
    public ApiEnvelope<OrderResponse> cancel(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @PathVariable String id) {
        return ApiEnvelope.of(orderService.cancelMine(id, authService.currentUser(authorization).id()));
    }

    @PutMapping("/{id}/status")
    public ApiEnvelope<OrderResponse> updateStatus(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @PathVariable String id,
            @Valid @RequestBody OrderStatusRequest request) {
        requireOrderingStaff(authService.currentUser(authorization));
        return ApiEnvelope.of(orderService.updateStatus(id, request.status()));
    }

    private void requireOrderingStaff(MiniProgramUserInfo user) {
        if (user.userType() != UserType.SYSTEM_USER && user.userType() != UserType.ORDERING_MERCHANT) {
            throw new ApiException(HttpStatus.FORBIDDEN, "ORDERING_STAFF_REQUIRED", "当前账号没有食堂订单处理权限。");
        }
    }
}
