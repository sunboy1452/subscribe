package com.yueguanji.backend.systemconfig;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Map;

public record SystemConfigurationRequest(
        @NotNull(message = "请选择菜品售卖周期。") MenuSaleMode menuSaleMode,
        List<Integer> weeklySaleDays,
        List<Integer> monthlySaleDays,
        ReservationDateMode reservationDateMode,
        @Size(max = 100, message = "预约时间区间最多配置 100 个。") List<ReservationTimeRange> reservationTimeRanges,
        Map<String, List<ReservationTimeRange>> reservationTimeRangesByService,
        Map<String, ReservationServiceSettings> reservationSettingsByService,
        Boolean reservationOpen,
        @Min(value = 1, message = "可预约日期数至少为 1 天。") @Max(value = 31, message = "可预约日期数不能超过 31 天。") Integer reservationDayCount,
        ReservationAvailabilityBoundary reservationAvailabilityBoundary,
        @Min(value = 0, message = "预约截止分钟数不能小于 0。") @Max(value = 999, message = "预约截止分钟数不能超过 999。") Integer reservationAvailabilityMinutes,
        Boolean reservationAutoComplete,
        Map<MealPeriod, MealTimeRange> mealPeriods,
        @NotNull(message = "请选择是否开放在线点餐。") Boolean onlineOrderingEnabled,
        @NotNull(message = "请选择订单取消规则。") OrderCancellationMode orderCancellationMode,
        @NotNull(message = "请设置取消时间。") @Min(value = 1, message = "取消时间至少为 1 分钟。") @Max(value = 1440, message = "取消时间不能超过 1440 分钟。") Integer orderCancellationWindowMinutes,
        @Min(value = 1, message = "每人每餐品限购至少为 1 份。") @Max(value = 100, message = "每人每餐品限购不能超过 100 份。") Integer perUserProductLimit,
        @Min(value = 1, message = "单次每餐品限购至少为 1 份。") @Max(value = 100, message = "单次每餐品限购不能超过 100 份。") Integer perOrderProductLimit) {}
