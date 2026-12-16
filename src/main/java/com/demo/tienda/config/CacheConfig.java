package com.demo.tienda.config;

import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Habilita la caché en memoria del catálogo (productos activos y tiendas). */
@Configuration
@EnableCaching
public class CacheConfig {

    public static final String CATALOGO = "catalogo";

    @Bean
    public CacheManager cacheManager() {
        return new ConcurrentMapCacheManager(CATALOGO);
    }
}
