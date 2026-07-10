package com.multitenancy;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;

/**
 * Entry point for the Hibernate multi-tenancy Spring Boot application.
 */
@SpringBootApplication
@EnableCaching
public class MultitenancyApplication {

    /**
     * Bootstraps the application and starts the embedded web server.
     *
     * @param args command-line arguments passed to Spring Boot
     */
    public static void main(String[] args) {
        SpringApplication.run(MultitenancyApplication.class, args);
    }
}
