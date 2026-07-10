package com.multitenancy.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.cache.CacheManager;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.TimeUnit;

/**
 * Configures Caffeine-backed caching for tenant metadata lookups.
 */
@Configuration
public class CacheConfig {

    /**
     * Creates a cache manager for the {@code tenantCache} region with a 10-minute
     * write expiry and a maximum of 200 entries.
     *
     * @return configured {@link CacheManager} bean
     */
    @Bean
    public CacheManager cacheManager() {
        CaffeineCacheManager manager = new CaffeineCacheManager("tenantCache");
        manager.setCaffeine(Caffeine.newBuilder()
                .expireAfterWrite(10, TimeUnit.MINUTES)
                .maximumSize(200));
        return manager;
    }
}
