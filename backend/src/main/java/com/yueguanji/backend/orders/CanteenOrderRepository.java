package com.yueguanji.backend.orders;

import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CanteenOrderRepository extends JpaRepository<CanteenOrder, String> {
    @Query("""
            select orderRecord from CanteenOrder orderRecord
            where (:keyword is null
                   or lower(orderRecord.id) like lower(concat('%', :keyword, '%'))
                   or lower(orderRecord.employeeName) like lower(concat('%', :keyword, '%')))
              and (:status is null or orderRecord.status = :status)
              and (:date is null or orderRecord.date = :date)
            """)
    Page<CanteenOrder> search(
            @Param("keyword") String keyword,
            @Param("status") CanteenOrderStatus status,
            @Param("date") LocalDate date,
            Pageable pageable);

    List<CanteenOrder> findByUserIdOrderByCreatedAtDesc(String userId);
    Optional<CanteenOrder> findByUserIdAndClientRequestId(String userId, String clientRequestId);
    List<CanteenOrder> findByDateAndStatusInOrderByPickupTimeAscCreatedAtAsc(LocalDate date, List<CanteenOrderStatus> statuses);

    @Query("""
            select coalesce(sum(item.quantity), 0)
            from CanteenOrder orderRecord join orderRecord.items item
            where orderRecord.userId = :userId
              and orderRecord.date = :date
              and orderRecord.status <> :cancelled
              and item.productId = :productId
            """)
    long sumActiveQuantityForUserAndProduct(
            @Param("userId") String userId,
            @Param("date") LocalDate date,
            @Param("productId") long productId,
            @Param("cancelled") CanteenOrderStatus cancelled);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select orderRecord from CanteenOrder orderRecord where orderRecord.id = :id")
    Optional<CanteenOrder> findByIdForUpdate(@Param("id") String id);

    long countByStatus(CanteenOrderStatus status);
    long countByDate(LocalDate date);

    @Query("select coalesce(sum(orderRecord.total), 0) from CanteenOrder orderRecord where orderRecord.date = :date and orderRecord.status <> :cancelled")
    java.math.BigDecimal sumRevenueByDate(@Param("date") LocalDate date, @Param("cancelled") CanteenOrderStatus cancelled);
}
