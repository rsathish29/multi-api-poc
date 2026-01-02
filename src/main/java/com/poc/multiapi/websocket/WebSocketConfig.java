package com.poc.multiapi.websocket;

import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

/**
 * WebSocket Configuration using STOMP protocol.
 * 
 * This configures:
 * - WebSocket endpoint at /ws
 * - Message broker with /topic prefix for broadcasting
 * - Application destination prefix /app for client-to-server messages
 */
@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    /**
     * Configure message broker.
     * - /topic: Prefix for broadcasting messages to all subscribers
     * - /queue: Prefix for user-specific messages
     * - /app: Prefix for messages from client to server
     */
    @Override
    public void configureMessageBroker(MessageBrokerRegistry config) {
        // Enable a simple memory-based message broker for broadcasting
        // /topic - for broadcasting to multiple subscribers
        // /queue - for point-to-point messaging
        config.enableSimpleBroker("/topic", "/queue");
        
        // Prefix for messages from client to server
        config.setApplicationDestinationPrefixes("/app");
    }

    /**
     * Register STOMP endpoints.
     * Clients connect to /ws to establish WebSocket connection.
     */
    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        // WebSocket endpoint
        registry.addEndpoint("/ws")
                .setAllowedOriginPatterns("*")
                .withSockJS(); // Enable SockJS fallback for browsers that don't support WebSocket
        
        // Also add a pure WebSocket endpoint without SockJS
        registry.addEndpoint("/ws-native")
                .setAllowedOriginPatterns("*");
    }
}

