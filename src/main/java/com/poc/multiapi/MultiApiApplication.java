package com.poc.multiapi;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Main application class for the Multi-API POC.
 * This application demonstrates different API formats:
 * - REST (HTTP/JSON)
 * - gRPC (Protocol Buffers)
 * - GraphQL
 * - WebSocket (STOMP)
 */
@SpringBootApplication
public class MultiApiApplication {

    public static void main(String[] args) {
        SpringApplication.run(MultiApiApplication.class, args);
    }
}

