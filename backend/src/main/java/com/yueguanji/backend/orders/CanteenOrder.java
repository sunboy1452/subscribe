package com.yueguanji.backend.orders;

import com.yueguanji.backend.systemconfig.MealPeriod;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "canteen_orders", uniqueConstraints = @UniqueConstraint(
        name = "uk_canteen_order_user_request", columnNames = {"user_id", "client_request_id"}))
public class CanteenOrder {
    @Id
    @Column(length = 40)
    private String id;

    @Column(name = "user_id", nullable = false, length = 36)
    private String userId;

    @Column(name = "client_request_id", length = 64)
    private String clientRequestId;

    @Column(name = "employee_name", nullable = false, length = 80)
    private String employeeName;

    @Column(nullable = false, length = 100)
    private String department;

    @Column(name = "order_date", nullable = false)
    private LocalDate date;

    @Enumerated(EnumType.STRING)
    @Column(name = "meal_period", nullable = false, length = 20)
    private MealPeriod mealPeriod;

    @Column(name = "pickup_time", nullable = false, length = 40)
    private String pickupTime;

    @Column(length = 500)
    private String note;

    @Column(name = "cancellation_note", length = 500)
    private String cancellationNote;

    @Enumerated(EnumType.STRING)
    @Column(name = "cancellation_source", length = 20)
    private OrderCancellationSource cancellationSource;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal total;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CanteenOrderStatus status;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("id ASC")
    private List<CanteenOrderItem> items = new ArrayList<>();

    protected CanteenOrder() {}

    public CanteenOrder(String id, String userId, String clientRequestId, String employeeName, String department, LocalDate date,
            MealPeriod mealPeriod, String pickupTime, String note, BigDecimal total) {
        this.id = id;
        this.userId = userId;
        this.clientRequestId = clientRequestId;
        this.employeeName = employeeName;
        this.department = department;
        this.date = date;
        this.mealPeriod = mealPeriod;
        this.pickupTime = pickupTime;
        this.note = note;
        this.total = total;
        this.status = CanteenOrderStatus.PENDING;
        this.createdAt = Instant.now();
    }

    public void addItem(CanteenOrderItem item) {
        item.attachTo(this);
        this.items.add(item);
    }

    public void setStatus(CanteenOrderStatus status) {
        this.status = status;
    }

    public void setCancellationNote(String cancellationNote) {
        this.cancellationNote = cancellationNote;
    }

    public void setCancellationSource(OrderCancellationSource cancellationSource) {
        this.cancellationSource = cancellationSource;
    }

    public String getId() { return id; }
    public String getUserId() { return userId; }
    public String getClientRequestId() { return clientRequestId; }
    public String getEmployeeName() { return employeeName; }
    public String getDepartment() { return department; }
    public LocalDate getDate() { return date; }
    public MealPeriod getMealPeriod() { return mealPeriod; }
    public String getPickupTime() { return pickupTime; }
    public String getNote() { return note; }
    public String getCancellationNote() { return cancellationNote; }
    public OrderCancellationSource getCancellationSource() { return cancellationSource; }
    public BigDecimal getTotal() { return total; }
    public CanteenOrderStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public List<CanteenOrderItem> getItems() { return items; }
}
