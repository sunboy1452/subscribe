package com.yueguanji.backend.products;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<DishProduct, Long> {
    @Query("""
            select dish from DishProduct dish
            where (:keyword is null or lower(dish.name) like lower(concat('%', :keyword, '%')))
              and (:category is null or dish.category = :category)
              and (:active is null or dish.active = :active)
              and (:stockFilter is null
                   or (:stockFilter = 'LOW' and dish.stock > 0 and dish.stock < 10)
                   or (:stockFilter = 'OUT' and dish.stock = 0))
            """)
    Page<DishProduct> search(
            @Param("keyword") String keyword,
            @Param("category") String category,
            @Param("active") Boolean active,
            @Param("stockFilter") String stockFilter,
            Pageable pageable);

    List<DishProduct> findByActiveTrueOrderByNameAscIdAsc();
    long countByActiveTrue();
    long countByCategory(String category);
    long countByStockLessThan(int stock);
    long countByActiveTrueAndStockGreaterThan(int stock);
    List<DishProduct> findByActiveTrue();
    boolean existsByNameIgnoreCase(String name);
    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);
    boolean existsByImageUrlEndingWith(String suffix);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select dish from DishProduct dish where dish.id = :id")
    Optional<DishProduct> findByIdForUpdate(@Param("id") long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select dish from DishProduct dish where dish.id in :ids order by dish.id")
    List<DishProduct> findAllByIdForUpdate(@Param("ids") List<Long> ids);

    @Query("select coalesce(sum(dish.sold), 0) from DishProduct dish")
    long sumSold();
}
