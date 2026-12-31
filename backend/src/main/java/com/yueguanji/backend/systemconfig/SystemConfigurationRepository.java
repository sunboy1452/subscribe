package com.yueguanji.backend.systemconfig;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SystemConfigurationRepository extends JpaRepository<SystemConfiguration, String> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select configuration from SystemConfiguration configuration where configuration.id = :id")
    Optional<SystemConfiguration> findByIdForUpdate(@Param("id") String id);
}
