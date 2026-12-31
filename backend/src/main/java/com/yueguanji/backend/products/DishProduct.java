package com.yueguanji.backend.products;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "dishes")
public class DishProduct {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 80)
    private String name;

    @Column(nullable = false, length = 32)
    private String category;

    @Column(length = 500)
    private String description;

    @Column(length = 32)
    private String tag;

    @Column(nullable = false, precision = 8, scale = 2)
    private BigDecimal price;

    @Column(nullable = false)
    private int stock;

    @Column(nullable = false)
    private int sold;

    @Column(nullable = false)
    private boolean active;

    @Column(name = "auto_deactivated_by_stock")
    private Boolean autoDeactivatedByStock = false;

    @Column(name = "image_url", length = 512)
    private String imageUrl;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected DishProduct() {}

    public DishProduct(String name, String category, String description, String tag, BigDecimal price, int stock, int sold, boolean active, String imageUrl) {
        this.name = name;
        this.category = category;
        this.description = description;
        this.tag = tag;
        this.price = price;
        this.stock = stock;
        this.sold = sold;
        this.active = active && stock > 0;
        this.imageUrl = imageUrl;
        this.updatedAt = Instant.now();
    }

    public void update(String name, String category, String description, String tag, BigDecimal price, int stock, boolean active, String imageUrl) {
        this.name = name;
        this.category = category;
        this.description = description;
        this.tag = tag;
        this.price = price;
        this.stock = stock;
        this.active = active && stock > 0;
        if (stock == 0) {
            this.autoDeactivatedByStock = false;
        } else if (Boolean.TRUE.equals(this.autoDeactivatedByStock) && !active) {
            this.active = true;
            this.autoDeactivatedByStock = false;
        } else if (active) {
            this.autoDeactivatedByStock = false;
        }
        this.imageUrl = imageUrl;
        this.updatedAt = Instant.now();
    }

    public void setActive(boolean active) {
        this.active = active && stock > 0;
        this.autoDeactivatedByStock = false;
        this.updatedAt = Instant.now();
    }

    public void setStock(int stock) {
        this.stock = stock;
        if (stock == 0) {
            this.active = false;
            this.autoDeactivatedByStock = false;
        } else if (Boolean.TRUE.equals(this.autoDeactivatedByStock)) {
            this.active = true;
            this.autoDeactivatedByStock = false;
        }
        this.updatedAt = Instant.now();
    }

    public void addStock(int quantity) {
        this.stock += quantity;
        if (this.stock > 0 && Boolean.TRUE.equals(this.autoDeactivatedByStock)) {
            this.active = true;
            this.autoDeactivatedByStock = false;
        }
        this.updatedAt = Instant.now();
    }

    public void recordSale(int quantity) {
        this.stock -= quantity;
        this.sold += quantity;
        if (this.stock == 0) {
            this.active = false;
            this.autoDeactivatedByStock = true;
        }
        this.updatedAt = Instant.now();
    }

    public void restoreSale(int quantity) {
        this.stock += quantity;
        this.sold = Math.max(0, this.sold - quantity);
        if (this.stock > 0 && Boolean.TRUE.equals(this.autoDeactivatedByStock)) {
            this.active = true;
            this.autoDeactivatedByStock = false;
        }
        this.updatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getCategory() { return category; }
    public String getDescription() { return description; }
    public String getTag() { return tag; }
    public BigDecimal getPrice() { return price; }
    public int getStock() { return stock; }
    public int getSold() { return sold; }
    public boolean isActive() { return active; }
    public String getImageUrl() { return imageUrl; }
    public Instant getUpdatedAt() { return updatedAt; }
}
