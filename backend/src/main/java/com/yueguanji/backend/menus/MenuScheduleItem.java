package com.yueguanji.backend.menus;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "menu_schedule_items", uniqueConstraints = @UniqueConstraint(name = "uk_menu_schedule_product", columnNames = {"schedule_id", "product_id"}))
public class MenuScheduleItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "schedule_id", nullable = false, length = 48)
    private String scheduleId;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    protected MenuScheduleItem() {}

    public MenuScheduleItem(String scheduleId, Long productId, int sortOrder) {
        this.scheduleId = scheduleId;
        this.productId = productId;
        this.sortOrder = sortOrder;
    }

    public String getScheduleId() { return scheduleId; }
    public Long getProductId() { return productId; }
    public int getSortOrder() { return sortOrder; }
}
