package com.yueguanji.backend.products;

import com.yueguanji.backend.common.ApiException;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProductTypeSettingService {
    private static final List<String> DEFAULT_NAMES = List.of("热菜", "素菜", "汤品");
    private final ProductTypeSettingRepository repository;
    private final ProductRepository productRepository;

    public ProductTypeSettingService(ProductTypeSettingRepository repository, ProductRepository productRepository) {
        this.repository = repository;
        this.productRepository = productRepository;
    }

    @Transactional
    public List<ProductTypeSettingResponse> list() {
        ensureDefaults();
        return repository.findAllByOrderBySortOrderAscNameAsc().stream()
                .map(ProductTypeSettingResponse::from)
                .toList();
    }

    @Transactional
    public ProductTypeSettingResponse create(ProductTypeNameRequest request) {
        ensureDefaults();
        String name = normalizeName(request.name());
        if (repository.findAll().stream().anyMatch(type -> type.getName().equalsIgnoreCase(name))) {
            throw ApiException.badRequest("DUPLICATE_PRODUCT_TYPE", "这个菜品类型已经存在。");
        }
        ProductTypeSetting saved = repository.save(new ProductTypeSetting(name, null, (int) repository.count()));
        return ProductTypeSettingResponse.from(saved);
    }

    @Transactional
    public ProductTypeSettingResponse updateImage(String name, ProductTypeImageRequest request) {
        ensureDefaults();
        ProductTypeSetting setting = repository.findById(normalizeName(name))
                .orElseThrow(() -> ApiException.notFound("PRODUCT_TYPE_NOT_FOUND", "未找到该菜品类型。"));
        String imageUrl = normalizeImageUrl(request.imageUrl());
        setting.updateImage(imageUrl);
        return ProductTypeSettingResponse.from(setting);
    }

    @Transactional
    public void delete(String name) {
        ensureDefaults();
        ProductTypeSetting setting = repository.findById(normalizeName(name))
                .orElseThrow(() -> ApiException.notFound("PRODUCT_TYPE_NOT_FOUND", "未找到该菜品类型。"));
        if (repository.count() <= 1) {
            throw ApiException.conflict("PRODUCT_TYPE_REQUIRED", "至少保留一种菜品类型。");
        }
        long productCount = productRepository.countByCategory(setting.getName());
        if (productCount > 0) {
            throw ApiException.conflict("PRODUCT_TYPE_IN_USE", "该类型下还有 " + productCount + " 道菜品，暂时无法移除。");
        }
        repository.delete(setting);
    }

    @Transactional
    public boolean contains(String name) {
        ensureDefaults();
        return repository.existsById(name);
    }

    @Transactional(readOnly = true)
    public boolean usesImageFile(String fileName) {
        return repository.existsByImageUrlEndingWith("/api/products/images/" + fileName);
    }

    private void ensureDefaults() {
        if (repository.count() != 0) return;
        for (int index = 0; index < DEFAULT_NAMES.size(); index++) {
            repository.save(new ProductTypeSetting(DEFAULT_NAMES.get(index), null, index));
        }
    }

    private String normalizeName(String value) {
        if (value == null || value.isBlank()) throw ApiException.badRequest("INVALID_PRODUCT_TYPE", "请输入菜品类型名称。");
        String name = value.trim();
        if (name.length() > 32) throw ApiException.badRequest("INVALID_PRODUCT_TYPE", "菜品类型名称不能超过 32 个字符。");
        return name;
    }

    private String normalizeImageUrl(String value) {
        if (value == null || value.isBlank()) return null;
        String imageUrl = value.trim();
        if (!imageUrl.matches("^(https?://[^/]+)?/api/products/images/[0-9a-fA-F-]{36}\\.(png|jpg|webp)$")) {
            throw ApiException.badRequest("INVALID_PRODUCT_TYPE_IMAGE", "菜品类型图片地址无效，请重新上传。");
        }
        return imageUrl;
    }
}
