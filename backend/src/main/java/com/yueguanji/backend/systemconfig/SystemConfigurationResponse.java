package com.yueguanji.backend.systemconfig;

import java.util.List;
import java.util.Map;

public record SystemConfigurationResponse(
        MenuSaleMode menuSaleMode,
        List<Integer> weeklySaleDays,
        List<Integer> monthlySaleDays,
        ReservationDateMode reservationDateMode,
        List<ReservationTimeRange> reservationTimeRanges,
        Map<String, List<ReservationTimeRange>> reservationTimeRangesByService,
        Map<String, ReservationServiceSettings> reservationSettingsByService,
        boolean reservationOpen,
        int reservationDayCount,
        ReservationAvailabilityBoundary reservationAvailabilityBoundary,
        int reservationAvailabilityMinutes,
        boolean reservationAutoComplete,
        Map<MealPeriod, MealTimeRange> mealPeriods,
        boolean onlineOrderingEnabled,
        OrderCancellationMode orderCancellationMode,
        int orderCancellationWindowMinutes,
        int perUserProductLimit,
        int perOrderProductLimit) {

    public static SystemConfigurationResponse from(SystemConfiguration configuration) {
        return new SystemConfigurationResponse(configuration.getMenuSaleMode(), configuration.getWeeklySaleDays(), configuration.getMonthlySaleDays(), configuration.getReservationDateMode(), configuration.getReservationTimeRanges(), configuration.getReservationTimeRangesByService(), configuration.getReservationSettingsByService(), configuration.isReservationOpen(), configuration.getReservationDayCount(), configuration.getReservationAvailabilityBoundary(), configuration.getReservationAvailabilityMinutes(), configuration.isReservationAutoComplete(), configuration.getMealPeriods(), configuration.isOnlineOrderingEnabled(), configuration.getOrderCancellationMode(), configuration.getOrderCancellationWindowMinutes(), configuration.getPerUserProductLimit(), configuration.getPerOrderProductLimit());
    }
}
