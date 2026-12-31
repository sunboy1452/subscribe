package com.yueguanji.backend.products;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;

@Entity
@Table(name = "dish_likes", uniqueConstraints = @UniqueConstraint(
        name = "uk_dish_like_user_product", columnNames = {"user_id", "product_id"}))
public class DishLike {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false, length = 36)
    private String userId;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected DishLike() {}

    public DishLike(String userId, Long productId) {
        this.userId = userId;
        this.productId = productId;
        this.createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public String getUserId() { return userId; }
    public Long getProductId() { return productId; }
}
