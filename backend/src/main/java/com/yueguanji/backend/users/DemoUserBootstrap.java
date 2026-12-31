package com.yueguanji.backend.users;

import java.time.LocalDate;
import java.util.List;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Order(0)
public class DemoUserBootstrap implements CommandLineRunner {
    private final EmployeeUserRepository repository;

    public DemoUserBootstrap(EmployeeUserRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (repository.count() > 0) return;
        repository.saveAll(List.of(
                new EmployeeUser("01862", "林同学", "产品研发部", "138****6218", UserStatus.ENABLED, UserType.ORDINARY_USER, LocalDate.parse("2025-11-02"), null, null),
                new EmployeeUser("01841", "周先生", "设计部", "139****3401", UserStatus.ENABLED, UserType.ORDINARY_USER, LocalDate.parse("2025-10-28"), null, null),
                new EmployeeUser("01793", "许女士", "市场部", "136****7290", UserStatus.ENABLED, UserType.ORDINARY_USER, LocalDate.parse("2025-10-15"), null, null),
                new EmployeeUser("01765", "王同学", "财务部", "137****4066", UserStatus.DISABLED, UserType.ORDINARY_USER, LocalDate.parse("2025-09-23"), null, null),
                new EmployeeUser("01698", "赵女士", "行政部", "135****1493", UserStatus.ENABLED, UserType.ORDINARY_USER, LocalDate.parse("2025-08-11"), null, null)));
    }
}
