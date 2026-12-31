package com.yueguanji.backend.reservations;

import java.time.Instant;
import java.time.LocalDate;

public record ReservationResponse(
        String id,
        String userId,
        String employee,
        String department,
        String service,
        LocalDate date,
        String time,
        ReservationStatus status,
        Instant createdAt) {
    public static ReservationResponse from(Reservation reservation) {
        return new ReservationResponse(
                reservation.getId(), reservation.getUserId(), reservation.getEmployeeName(), reservation.getDepartment(),
                reservation.getServiceName(), reservation.getDate(), reservation.getTime(), reservation.getStatus(), reservation.getCreatedAt());
    }
}
