package com.yueguanji.backend.users;

import jakarta.validation.constraints.NotNull;

public record UserStatusRequest(@NotNull(message = "请选择账号状态。") UserStatus status) {}
