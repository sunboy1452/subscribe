package com.yueguanji.backend.menus;

import com.yueguanji.backend.systemconfig.MenuSaleMode;
import com.yueguanji.backend.systemconfig.MealPeriod;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "menu_schedules")
public class MenuSchedule {
    @Id
    @Column(length = 48)
    private String id;

    @Enumerated(EnumType.STRING)
    @Column(name = "sale_mode", nullable = false, length = 24)
    private MenuSaleMode mode;

    @Column(name = "sale_day_key", nullable = false, length = 16)
    private String saleDayKey;

    @Enumerated(EnumType.STRING)
    @Column(name = "meal_period", length = 24)
    private MealPeriod mealPeriod;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private MenuScheduleStatus status;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "published_at")
    private Instant publishedAt;

    protected MenuSchedule() {}

    public MenuSchedule(String id, MenuSaleMode mode, String saleDayKey, MealPeriod mealPeriod) {
        this.id = id;
        this.mode = mode;
        this.saleDayKey = saleDayKey;
        this.mealPeriod = mealPeriod;
        this.status = MenuScheduleStatus.DRAFT;
        this.updatedAt = Instant.now();
    }

    public void saveDraft() {
        this.status = MenuScheduleStatus.DRAFT;
        this.publishedAt = null;
        this.updatedAt = Instant.now();
    }

    public void publish() {
        this.status = MenuScheduleStatus.PUBLISHED;
        this.publishedAt = Instant.now();
        this.updatedAt = this.publishedAt;
    }

    public String getId() { return id; }
    public MenuSaleMode getMode() { return mode; }
    public String getSaleDayKey() { return saleDayKey; }
    public MealPeriod getMealPeriod() { return mealPeriod == null ? MealPeriod.LUNCH : mealPeriod; }
    public MenuScheduleStatus getStatus() { return status; }
    public Instant getUpdatedAt() { return updatedAt; }
    public Instant getPublishedAt() { return publishedAt; }
}
