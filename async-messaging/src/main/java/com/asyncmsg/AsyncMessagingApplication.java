package com.asyncmsg;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

/**
 * Main entry point for the Async Messaging REST Service.
 * @EnableAsync activates Spring's asynchronous method execution capability.
 */
@SpringBootApplication
@EnableAsync
public class AsyncMessagingApplication {

    public static void main(String[] args) {
        SpringApplication.run(AsyncMessagingApplication.class, args);
        System.out.println("===========================================");
        System.out.println("  Async Messaging REST Service STARTED");
        System.out.println("  URL : http://localhost:8080");
        System.out.println("  H2  : http://localhost:8080/h2-console");
        System.out.println("===========================================");
    }
}
