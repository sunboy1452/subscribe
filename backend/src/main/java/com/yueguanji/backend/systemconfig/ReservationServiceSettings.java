package com.yueguanji.backend.systemconfig;

import java.util.List;

public record ReservationServiceSettings(
        ReservationDateMode dateMode,
        int dayCount,
        ReservationAvailabilityBoundary availabilityBoundary,
        int availabilityMinutes,
        boolean autoComplete,
        ReservationRestDayMode restDayMode,
        List<Integer> weeklyRestDays,
        List<Integer> monthlyRestDays) {

    public static ReservationServiceSettings defaults() {
        return new ReservationServiceSettings(
                ReservationDateMode.SINGLE_DATE,
                7,
                ReservationAvailabilityBoundary.END_BEFORE,
                0,
                false,
                ReservationRestDayMode.WEEKLY,
                List.of(),
                List.of());
    }
}
