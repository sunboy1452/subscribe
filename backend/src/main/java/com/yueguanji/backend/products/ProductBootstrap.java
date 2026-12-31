package com.yueguanji.backend.products;

import java.math.BigDecimal;
import java.util.List;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Order(1)
public class ProductBootstrap implements CommandLineRunner {
    private final ProductRepository productRepository;

    public ProductBootstrap(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (productRepository.count() > 0) return;
        productRepository.saveAll(List.of(
                new DishProduct("香菇滑鸡", "热菜", "香菇与鸡肉鲜香入味。", "招牌", new BigDecimal("18.00"), 12, 86, true, null),
                new DishProduct("红烧肉", "热菜", "慢火炖煮，软糯浓香。", "", new BigDecimal("22.00"), 8, 72, true, null),
                new DishProduct("蒜蓉西兰花", "素菜", "蒜香清爽，现炒时蔬。", "素食", new BigDecimal("10.00"), 20, 56, true, null),
                new DishProduct("玉米排骨汤", "汤品", "玉米与排骨慢炖鲜汤。", "", new BigDecimal("8.00"), 16, 39, true, null),
                new DishProduct("清炒时蔬", "素菜", "每日时蔬清炒。", "素食", new BigDecimal("9.00"), 0, 33, false, null),
                new DishProduct("番茄蛋汤", "汤品", "番茄和鸡蛋煮制的家常汤。", "", new BigDecimal("7.00"), 14, 28, true, null)));
    }
}
