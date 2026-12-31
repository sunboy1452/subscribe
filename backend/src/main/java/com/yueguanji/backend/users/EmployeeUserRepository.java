package com.yueguanji.backend.users;

import java.util.Optional;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EmployeeUserRepository extends JpaRepository<EmployeeUser, String> {
    @Query("""
            select user from EmployeeUser user
            where (:status is null or user.status = :status)
              and (:userType is null or user.userType = :userType)
              and (:keyword is null
                   or lower(user.id) like lower(concat('%', :keyword, '%'))
                   or lower(user.name) like lower(concat('%', :keyword, '%'))
                   or lower(coalesce(user.realName, '')) like lower(concat('%', :keyword, '%'))
                   or lower(coalesce(user.email, '')) like lower(concat('%', :keyword, '%'))
                   or lower(coalesce(user.wechatId, '')) like lower(concat('%', :keyword, '%'))
                   or lower(user.phone) like lower(concat('%', :keyword, '%'))
                   or lower(coalesce(user.username, '')) like lower(concat('%', :keyword, '%')))
            """)
    Page<EmployeeUser> search(
            @Param("keyword") String keyword,
            @Param("status") UserStatus status,
            @Param("userType") UserType userType,
            Pageable pageable);

    long countByStatus(UserStatus status);
    long countByUserType(UserType userType);
    Optional<EmployeeUser> findByName(String name);
    Optional<EmployeeUser> findByUsernameIgnoreCase(String username);
    Optional<EmployeeUser> findByMiniProgramOpenId(String miniProgramOpenId);
    List<EmployeeUser> findAllByPhone(String phone);
    boolean existsByProtectedAccountTrue();
}
