package com.yueguanji.backend.reservations;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;

public record ReservationCreateRequest(
        @NotBlank(message = "请选择预约服务。") @Size(max = 100, message = "服务名称过长。") String service,
        @NotEmpty(message = "请至少选择一个预约日期。") @Size(max = 31, message = "一次最多选择 31 个预约日期。") List<@NotNull(message = "预约日期不能为空。") LocalDate> dates,
        @NotBlank(message = "请选择预约时间。") @Size(max = 80, message = "预约时间过长。") String time,
        @Size(max = 100, message = "预约请求编号过长。") String clientRequestId) {}
