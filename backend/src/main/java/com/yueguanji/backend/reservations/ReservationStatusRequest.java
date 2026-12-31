package com.yueguanji.backend.reservations;

import jakarta.validation.constraints.NotNull;

public record ReservationStatusRequest(@NotNull(message = "请选择预约状态。") ReservationStatus status) {}
