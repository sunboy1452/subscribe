package com.yueguanji.backend.menus;

import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MenuScheduleItemRepository extends JpaRepository<MenuScheduleItem, Long> {
    List<MenuScheduleItem> findByScheduleIdOrderBySortOrderAscIdAsc(String scheduleId);
    List<MenuScheduleItem> findByScheduleIdInOrderByScheduleIdAscSortOrderAscIdAsc(Collection<String> scheduleIds);
    List<MenuScheduleItem> findByProductId(Long productId);
    boolean existsByProductId(Long productId);
    void deleteByScheduleId(String scheduleId);
}
