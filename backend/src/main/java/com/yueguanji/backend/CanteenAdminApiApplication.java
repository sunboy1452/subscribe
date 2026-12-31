package com.yueguanji.backend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class CanteenAdminApiApplication {
    public static void main(String[] args) {
        SpringApplication.run(CanteenAdminApiApplication.class, args);
    }
}
