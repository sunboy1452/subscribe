package com.yueguanji.backend.users;

import com.yueguanji.backend.auth.AuthService;
import com.yueguanji.backend.common.ApiEnvelope;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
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

@RestController
@RequestMapping("/api/users")
public class EmployeeUserController {
    private final AuthService authService;
    private final EmployeeUserService userService;

    public EmployeeUserController(AuthService authService, EmployeeUserService userService) {
        this.authService = authService;
        this.userService = userService;
    }

    @GetMapping
    public ApiEnvelope<UserPageResponse> list(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) UserStatus status,
            @RequestParam(required = false) String userType,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize) {
        authService.authenticate(authorization);
        UserType parsedUserType = userType == null || userType.isBlank() ? null : UserType.fromLabel(userType.trim());
        return ApiEnvelope.of(userService.list(keyword, status, parsedUserType, page, pageSize));
    }

    @GetMapping("/{id}")
    public ApiEnvelope<UserResponse> get(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @PathVariable String id) {
        authService.authenticate(authorization);
        return ApiEnvelope.of(userService.get(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiEnvelope<UserResponse> create(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @Valid @RequestBody UserWriteRequest request) {
        authService.authenticate(authorization);
        return ApiEnvelope.of(userService.create(request));
    }

    @PutMapping("/{id}")
    public ApiEnvelope<UserResponse> update(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @PathVariable String id,
            @Valid @RequestBody UserUpdateRequest request) {
        authService.authenticate(authorization);
        return ApiEnvelope.of(userService.update(id, request));
    }

    @PatchMapping("/{id}/status")
    public ApiEnvelope<UserResponse> updateStatus(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @PathVariable String id,
            @Valid @RequestBody UserStatusRequest request) {
        authService.authenticate(authorization);
        return ApiEnvelope.of(userService.updateStatus(id, request.status()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @PathVariable String id) {
        authService.authenticate(authorization);
        userService.delete(id);
    }
}
