package com.yueguanji.backend.products;

import com.yueguanji.backend.common.ApiException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DishLikeService {
    private final DishLikeRepository likeRepository;
    private final ProductRepository productRepository;

    public DishLikeService(DishLikeRepository likeRepository, ProductRepository productRepository) {
        this.likeRepository = likeRepository;
        this.productRepository = productRepository;
    }

    @Transactional(readOnly = true)
    public Map<Long, DishLikeState> statesFor(String userId, List<Long> productIds) {
        if (productIds.isEmpty()) return Map.of();

        Map<Long, Long> counts = new HashMap<>();
        likeRepository.countByProductIds(productIds).forEach(row -> counts.put(row.getProductId(), row.getLikeCount()));
        Set<Long> likedProductIds = new HashSet<>(likeRepository.findProductIdByUserId(userId));
        Map<Long, DishLikeState> states = new HashMap<>();
        productIds.stream().distinct().forEach(productId -> states.put(productId,
                new DishLikeState(productId, counts.getOrDefault(productId, 0L), likedProductIds.contains(productId))));
        return states;
    }

    @Transactional
    public DishLikeState like(String userId, long productId) {
        DishProduct product = productRepository.findByIdForUpdate(productId)
                .orElseThrow(() -> ApiException.notFound("PRODUCT_NOT_FOUND", "未找到该菜品。"));
        Optional<DishLike> existing = likeRepository.findByUserIdAndProductId(userId, productId);
        if (existing.isEmpty()) {
            if (!product.isActive()) throw ApiException.conflict("PRODUCT_NOT_AVAILABLE", "该菜品当前不可点赞。");
            likeRepository.save(new DishLike(userId, productId));
        }
        return new DishLikeState(productId, likeRepository.countByProductId(productId), true);
    }

    @Transactional
    public DishLikeState unlike(String userId, long productId) {
        productRepository.findByIdForUpdate(productId)
                .orElseThrow(() -> ApiException.notFound("PRODUCT_NOT_FOUND", "未找到该菜品。"));
        likeRepository.findByUserIdAndProductId(userId, productId).ifPresent(likeRepository::delete);
        return new DishLikeState(productId, likeRepository.countByProductId(productId), false);
    }

    @Transactional
    public void deleteLikesForProduct(long productId) {
        likeRepository.deleteByProductId(productId);
    }

    @Transactional
    public void deleteLikesForUser(String userId) {
        likeRepository.deleteByUserId(userId);
    }
}
