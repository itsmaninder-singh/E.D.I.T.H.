package com.upi.api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication(scanBasePackages = "com.upi")
@EntityScan(basePackages = "com.upi.infra.persistence.entity")
@EnableJpaRepositories(basePackages = "com.upi.infra.persistence.repository")
@EnableScheduling
public class OfflineUpiApplication {
    public static void main(String[] args) {
        SpringApplication.run(OfflineUpiApplication.class, args);
    }
}
