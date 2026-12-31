package com.yueguanji.backend.systemconfig;

import java.util.stream.IntStream;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class SystemConfigurationBootstrap implements CommandLineRunner {
    private final SystemConfigurationRepository repository;

    public SystemConfigurationBootstrap(SystemConfigurationRepository repository) {
        this.repository = repository;
    }

    @Override
    public void run(String... args) {
        if (repository.existsById(SystemConfiguration.SINGLETON_ID)) return;
        repository.save(new SystemConfiguration(
                MenuSaleMode.WEEKLY,
                IntStream.rangeClosed(1, 7).boxed().toList(),
                IntStream.rangeClosed(1, 31).boxed().toList(),
                ReservationDateMode.SINGLE_DATE,
                SystemConfiguration.defaultReservationTimeRanges(),
                SystemConfiguration.defaultMealPeriods()));
    }
}
