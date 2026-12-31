package com.yueguanji.backend.reservations;

import com.yueguanji.backend.systemconfig.ReservationDateMode;
import java.util.List;

public record ReservationOptionsResponse(
        List<ServiceOption> services,
        List<SlotOption> slots,
        boolean reservationOpen,
        int reservationDayCount,
        ReservationDateMode reservationDateMode) {

    public record ServiceOption(String id, String name, String description) {}
    public record SlotOption(String time, int capacity, int remaining, boolean available) {}
}
