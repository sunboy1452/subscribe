package com.yueguanji.backend.reservations;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "reservations", uniqueConstraints = @UniqueConstraint(name = "uk_reservation_request_date", columnNames = {"user_id", "client_request_id", "reservation_date"}))
public class Reservation {
    @Id
    @Column(length = 40)
    private String id;

    @Column(name = "user_id", nullable = false, length = 36)
    private String userId;

    @Column(name = "employee_name", nullable = false, length = 100)
    private String employeeName;

    @Column(nullable = false, length = 100)
    private String department;

    @Column(name = "service_name", nullable = false, length = 100)
    private String serviceName;

    @Column(name = "reservation_date", nullable = false)
    private LocalDate date;

    @Column(name = "time_slot", nullable = false, length = 80)
    private String time;

    @Column(name = "client_request_id", length = 100)
    private String clientRequestId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private ReservationStatus status;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected Reservation() {}

    public Reservation(String id, String userId, String employeeName, String department, String serviceName, LocalDate date, String time, String clientRequestId) {
        this.id = id;
        this.userId = userId;
        this.employeeName = employeeName;
        this.department = department;
        this.serviceName = serviceName;
        this.date = date;
        this.time = time;
        this.clientRequestId = clientRequestId;
        this.status = ReservationStatus.PENDING;
        this.createdAt = Instant.now();
    }

    public void updateStatus(ReservationStatus status) {
        this.status = status;
    }

    public String getId() { return id; }
    public String getUserId() { return userId; }
    public String getEmployeeName() { return employeeName; }
    public String getDepartment() { return department; }
    public String getServiceName() { return serviceName; }
    public LocalDate getDate() { return date; }
    public String getTime() { return time; }
    public ReservationStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
}
