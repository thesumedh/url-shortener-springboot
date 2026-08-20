package com.sumedh.urlshortener;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * UrlShortenerApplication — The Entry Point of our Spring Boot App
 *
 * When you run "java -jar url-shortener.jar", Java looks for a main() method.
 * This is that main method.
 *
 * @SpringBootApplication is a "meta-annotation" — it combines 3 annotations:
 *   1. @Configuration      → This class can define Spring beans (@Bean methods)
 *   2. @EnableAutoConfiguration → Spring Boot auto-configures based on jars in classpath
 *                                 (e.g., sees H2 jar → auto-configures datasource)
 *   3. @ComponentScan      → Spring scans this package and all sub-packages
 *                            for @Component, @Service, @Repository, @Controller etc.
 *
 * Concept — Spring IoC Container:
 *   Spring manages object creation for us. Instead of calling "new UserService()",
 *   we tell Spring "I need a UserService" via @Autowired, and Spring creates it.
 *   This is called "Inversion of Control" (IoC) — the framework controls object lifecycle.
 */
@SpringBootApplication
public class UrlShortenerApplication {

    /**
     * The main method — standard Java entry point.
     * SpringApplication.run() does a LOT of work:
     *   1. Creates the Spring ApplicationContext (the IoC container)
     *   2. Starts embedded Tomcat server on port 8080
     *   3. Scans for and instantiates all Spring beans
     *   4. Sets up database connections, JPA, etc.
     *   5. Registers all REST endpoints
     */
    public static void main(String[] args) {
        SpringApplication.run(UrlShortenerApplication.class, args);
    }
}
