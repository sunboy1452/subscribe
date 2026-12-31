package com.yueguanji.backend.products;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductTypeSettingRepository extends JpaRepository<ProductTypeSetting, String> {
    List<ProductTypeSetting> findAllByOrderBySortOrderAscNameAsc();
    boolean existsByImageUrlEndingWith(String suffix);
}
