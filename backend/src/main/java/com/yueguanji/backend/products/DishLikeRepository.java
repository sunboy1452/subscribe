package com.yueguanji.backend.products;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DishLikeRepository extends JpaRepository<DishLike, Long> {
    Optional<DishLike> findByUserIdAndProductId(String userId, Long productId);
    long countByProductId(Long productId);
    List<Long> findProductIdByUserId(String userId);
    void deleteByProductId(Long productId);
    void deleteByUserId(String userId);

    @Query("""
            select dishLike.productId as productId, count(dishLike.id) as likeCount
            from DishLike dishLike
            where dishLike.productId in :productIds
            group by dishLike.productId
            """)
    List<ProductLikeCount> countByProductIds(@Param("productIds") List<Long> productIds);

    interface ProductLikeCount {
        Long getProductId();
        Long getLikeCount();
    }
}
