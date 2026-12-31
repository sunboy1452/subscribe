package com.yueguanji.backend.announcements;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AnnouncementRepository extends JpaRepository<Announcement, Long> {
    @Query("""
            select announcement from Announcement announcement
            where (:keyword is null or lower(announcement.title) like lower(concat('%', :keyword, '%')))
              and (:type is null or announcement.type = :type)
              and (:status is null or announcement.status = :status)
            """)
    Page<Announcement> search(
            @Param("keyword") String keyword,
            @Param("type") String type,
            @Param("status") AnnouncementStatus status,
            Pageable pageable);

    long countByStatus(AnnouncementStatus status);
}
