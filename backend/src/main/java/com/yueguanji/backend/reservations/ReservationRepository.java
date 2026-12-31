package com.yueguanji.backend.reservations;

import java.time.LocalDate;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReservationRepository extends JpaRepository<Reservation, String> {
    @Query("""
            select reservation from Reservation reservation
            where (:keyword is null
                   or lower(reservation.id) like lower(concat('%', :keyword, '%'))
                   or lower(reservation.employeeName) like lower(concat('%', :keyword, '%'))
                   or lower(reservation.department) like lower(concat('%', :keyword, '%')))
              and (:status is null or reservation.status = :status)
              and (:serviceName is null or reservation.serviceName = :serviceName)
              and (:date is null or reservation.date = :date)
            """)
    Page<Reservation> search(
            @Param("keyword") String keyword,
            @Param("status") ReservationStatus status,
            @Param("serviceName") String serviceName,
            @Param("date") LocalDate date,
            Pageable pageable);

    Page<Reservation> findByUserId(String userId, Pageable pageable);
    List<Reservation> findByUserIdAndClientRequestIdOrderByDateAsc(String userId, String clientRequestId);
    List<Reservation> findByServiceNameAndDateAndStatusNot(String serviceName, LocalDate date, ReservationStatus status);
    List<Reservation> findByUserIdAndServiceNameAndDateAndStatusNot(String userId, String serviceName, LocalDate date, ReservationStatus status);
    List<Reservation> findByStatusAndDateLessThanEqual(ReservationStatus status, LocalDate date);
    long countByStatus(ReservationStatus status);
    long countByDate(LocalDate date);
    long countByServiceNameContainingIgnoreCase(String serviceName);

    @Query("select distinct reservation.serviceName from Reservation reservation order by reservation.serviceName")
    List<String> findServiceNames();
}
