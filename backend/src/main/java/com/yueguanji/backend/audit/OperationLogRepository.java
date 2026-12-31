package com.yueguanji.backend.audit;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OperationLogRepository extends JpaRepository<OperationLog, String> {
    @Query("""
            select log from OperationLog log
            where (:keyword is null
                   or lower(log.path) like lower(concat('%', :keyword, '%'))
                   or lower(coalesce(log.actorName, '')) like lower(concat('%', :keyword, '%'))
                   or lower(coalesce(log.actorId, '')) like lower(concat('%', :keyword, '%'))
                   or lower(log.ipAddress) like lower(concat('%', :keyword, '%')))
              and (:method is null or log.method = :method)
              and (:success is null
                   or (:success = true and log.statusCode >= 200 and log.statusCode < 400)
                   or (:success = false and log.statusCode >= 400))
            """)
    Page<OperationLog> search(
            @Param("keyword") String keyword,
            @Param("method") String method,
            @Param("success") Boolean success,
            Pageable pageable);

    long countByStatusCodeBetween(int minimum, int maximum);
    long countByStatusCodeGreaterThanEqual(int minimum);
}
