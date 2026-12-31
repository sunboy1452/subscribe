package com.yueguanji.backend.products;

import com.yueguanji.backend.common.ApiException;
import com.yueguanji.backend.menus.MenuScheduleService;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProductService {
    private final ProductRepository repository;
    private final MenuScheduleService menuScheduleService;
    private final ProductTypeSettingService productTypeSettingService;
    private final ProductImageStorageService imageStorageService;
    private final DishLikeService dishLikeService;

    public ProductService(ProductRepository repository, MenuScheduleService menuScheduleService, ProductTypeSettingService productTypeSettingService, ProductImageStorageService imageStorageService, DishLikeService dishLikeService) {
        this.repository = repository;
        this.menuScheduleService = menuScheduleService;
        this.productTypeSettingService = productTypeSettingService;
        this.imageStorageService = imageStorageService;
        this.dishLikeService = dishLikeService;
    }

    @Transactional(readOnly = true)
    public ProductPageResponse list(String keyword, String category, Boolean active, String stockFilter, int requestedPage, int requestedPageSize) {
        int page = Math.max(1, requestedPage);
        int pageSize = Math.min(100, Math.max(1, requestedPageSize));
        String normalizedKeyword = keyword == null || keyword.isBlank() ? null : keyword.trim();
        String normalizedCategory = category == null || category.isBlank() ? null : category.trim();
        String normalizedStockFilter = stockFilter == null || stockFilter.isBlank() ? null : stockFilter.trim().toUpperCase(java.util.Locale.ROOT);
        if (normalizedStockFilter != null && !List.of("LOW", "OUT").contains(normalizedStockFilter)) {
            throw ApiException.badRequest("INVALID_STOCK_FILTER", "库存筛选条件无效。");
        }
        Page<DishProduct> result = repository.search(
                normalizedKeyword,
                normalizedCategory,
                active,
                normalizedStockFilter,
                PageRequest.of(page - 1, pageSize, Sort.by(Sort.Direction.ASC, "name").and(Sort.by(Sort.Direction.ASC, "id"))));
        return new ProductPageResponse(
                result.getContent().stream().map(ProductResponse::from).toList(),
                new ProductPageResponse.Meta(page, pageSize, result.getTotalElements(), result.getTotalPages(), repository.count(), repository.countByActiveTrue(), repository.countByStockLessThan(10), repository.sumSold()));
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> listActive() {
        return repository.findByActiveTrueOrderByNameAscIdAsc().stream()
                .map(ProductResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public ProductResponse get(long id) {
        return ProductResponse.from(findProduct(id));
    }

    @Transactional
    public ProductResponse create(ProductWriteRequest request) {
        String name = request.name().trim();
        validateUniqueName(name, null);
        String category = normalizeCategory(request.category());
        boolean active = request.active() == null ? request.stock() > 0 : request.active();
        if (active && request.stock() == 0) throw ApiException.badRequest("PRODUCT_OUT_OF_STOCK", "库存为 0 的菜品不能上架。");
        DishProduct product = new DishProduct(name, category, normalizeOptional(request.description()), normalizeOptional(request.tag()), request.price(), request.stock(), 0, active, normalizeImageUrl(request.imageUrl()));
        return ProductResponse.from(repository.save(product));
    }

    @Transactional
    public ProductResponse update(long id, ProductWriteRequest request) {
        DishProduct product = findProduct(id);
        String name = request.name().trim();
        validateUniqueName(name, id);
        String category = normalizeCategory(request.category());
        boolean active = request.active() == null ? product.isActive() : request.active();
        if (active && request.stock() == 0) throw ApiException.badRequest("PRODUCT_OUT_OF_STOCK", "库存为 0 的菜品不能上架。");
        product.update(name, category, normalizeOptional(request.description()), normalizeOptional(request.tag()), request.price(), request.stock(), active, normalizeImageUrl(request.imageUrl()));
        if (Boolean.FALSE.equals(request.active())) product.setActive(false);
        return ProductResponse.from(product);
    }

    @Transactional
    public ProductResponse updateStatus(long id, boolean active) {
        DishProduct product = findProduct(id);
        if (active && product.getStock() == 0) throw ApiException.badRequest("PRODUCT_OUT_OF_STOCK", "库存为 0 的菜品不能上架。");
        product.setActive(active);
        return ProductResponse.from(product);
    }

    @Transactional
    public ProductBatchUpdateResponse setAllStatus(boolean active) {
        List<DishProduct> changedProducts = new ArrayList<>();
        int skippedCount = 0;
        for (DishProduct product : repository.findAll()) {
            if (active && product.getStock() <= 0) {
                skippedCount++;
            } else if (product.isActive() != active) {
                product.setActive(active);
                changedProducts.add(product);
            }
        }
        repository.saveAll(changedProducts);
        return new ProductBatchUpdateResponse(changedProducts.size(), skippedCount, 0);
    }

    @Transactional
    public ProductBatchUpdateResponse updateBatchStatus(List<Long> ids, boolean active) {
        List<DishProduct> products = findSelectedProducts(ids);
        List<DishProduct> changedProducts = new ArrayList<>();
        int skippedCount = 0;
        for (DishProduct product : products) {
            if (active && product.getStock() <= 0) {
                skippedCount++;
            } else if (product.isActive() != active) {
                product.setActive(active);
                changedProducts.add(product);
            }
        }
        repository.saveAll(changedProducts);
        return new ProductBatchUpdateResponse(changedProducts.size(), skippedCount, 0);
    }

    @Transactional
    public ProductBatchUpdateResponse updateBatchStock(List<Long> ids, int stock) {
        List<DishProduct> products = findSelectedProducts(ids);
        List<DishProduct> changedProducts = products.stream()
                .filter(product -> product.getStock() != stock)
                .toList();
        int offShelfCount = (int) changedProducts.stream().filter(product -> stock == 0 && product.isActive()).count();
        changedProducts.forEach(product -> product.setStock(stock));
        repository.saveAll(changedProducts);
        return new ProductBatchUpdateResponse(changedProducts.size(), 0, offShelfCount);
    }

    @Transactional
    public void delete(long id) {
        DishProduct product = repository.findByIdForUpdate(id)
                .orElseThrow(() -> ApiException.notFound("PRODUCT_NOT_FOUND", "未找到该菜品。"));
        dishLikeService.deleteLikesForProduct(id);
        menuScheduleService.removeProductFromSchedules(id);
        repository.delete(product);
    }

    @Transactional(readOnly = true)
    public void deleteImageIfUnused(String fileName) {
        if (fileName == null || !fileName.matches("[0-9a-fA-F-]{36}\\.(png|jpg|webp)")) {
            throw ApiException.notFound("PRODUCT_IMAGE_NOT_FOUND", "未找到该菜品图片。");
        }
        String suffix = "/api/products/images/" + fileName;
        if (repository.existsByImageUrlEndingWith(suffix) || productTypeSettingService.usesImageFile(fileName)) {
            throw ApiException.conflict("PRODUCT_IMAGE_IN_USE", "该图片仍被菜品或分类使用，不能清理。");
        }
        imageStorageService.delete(fileName);
    }

    private DishProduct findProduct(long id) {
        return repository.findById(id).orElseThrow(() -> ApiException.notFound("PRODUCT_NOT_FOUND", "未找到该菜品。"));
    }

    private List<DishProduct> findSelectedProducts(List<Long> ids) {
        if (ids == null || ids.isEmpty()) throw ApiException.badRequest("PRODUCT_SELECTION_REQUIRED", "请先勾选菜品。");
        if (new HashSet<>(ids).size() != ids.size()) throw ApiException.badRequest("DUPLICATE_PRODUCT_ID", "批量操作中包含重复菜品。");
        List<DishProduct> products = repository.findAllById(ids);
        if (products.size() != ids.size()) throw ApiException.badRequest("PRODUCT_NOT_FOUND", "部分菜品已不存在，请刷新后重试。");
        return products;
    }

    private String normalizeCategory(String value) {
        String category = value.trim();
        if (!productTypeSettingService.contains(category)) {
            throw ApiException.badRequest("INVALID_PRODUCT_CATEGORY", "请选择有效的菜品分类。");
        }
        return category;
    }

    private String normalizeImageUrl(String value) {
        if (value == null || value.isBlank()) return null;
        String imageUrl = value.trim();
        if (!imageUrl.matches("^(https?://[^/]+)?/api/products/images/[0-9a-fA-F-]{36}\\.(png|jpg|webp)$")) {
            throw ApiException.badRequest("INVALID_PRODUCT_IMAGE", "菜品主图地址无效，请重新上传。");
        }
        return imageUrl;
    }

    private String normalizeOptional(String value) {
        if (value == null || value.isBlank()) return null;
        return value.trim();
    }

    private void validateUniqueName(String name, Long currentId) {
        boolean duplicate = currentId == null
                ? repository.existsByNameIgnoreCase(name)
                : repository.existsByNameIgnoreCaseAndIdNot(name, currentId);
        if (duplicate) throw ApiException.conflict("DUPLICATE_PRODUCT_NAME", "已经有同名菜品，请修改菜品名称。");
    }

}
