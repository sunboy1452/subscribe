package com.yueguanji.backend.systemconfig;

import java.time.LocalTime;

public record ReservationTimeRange(LocalTime startTime, LocalTime endTime, Integer capacity) {
    public ReservationTimeRange(LocalTime startTime, LocalTime endTime) {
        this(startTime, endTime, 12);
    }
}
