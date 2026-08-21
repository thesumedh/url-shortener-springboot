package com.sumedh.urlshortener;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;

/**
 * UrlShortenerApplication — The Entry Point of our Spring Boot App
 *
 * @SpringBootApplication combines:
 *   1. @Configuration      → Can define Spring beans
 *   2. @EnableAutoConfiguration → Auto-configures based on classpath jars
 *                                 (sees Redis jar → auto-configures RedisTemplate)
 *   3. @ComponentScan      → Scans for @Component, @Service, @Repository, @Controller
 *
 * @EnableCaching — CRITICAL for Redis caching to work!
 *   This activates Spring's AOP-based caching infrastructure.
 *   Without this annotation, @Cacheable on service methods is silently ignored.
 *   With it, Spring wraps cached methods in a proxy that:
 *     1. Checks Redis before calling the real method (cache-aside lookup)
 *     2. Stores the result in Redis after the first call
 *     3. Returns cached value directly on subsequent calls (bypasses DB)
 *
 * Concept — @EnableCaching + @Cacheable (together):
 *   @EnableCaching = turns on the caching machinery (once, at app level)
 *   @Cacheable = marks which method results should be cached (per method)
 */
@SpringBootApplication
@EnableCaching
public class UrlShortenerApplication {

    /**
     * main() — Standard Java entry point.
     * SpringApplication.run() creates ApplicationContext, starts Tomcat,
     * instantiates all beans, sets up DB + Redis connections, registers endpoints.
     */
    public static void main(String[] args) {
        SpringApplication.run(UrlShortenerApplication.class, args);
    }
}
