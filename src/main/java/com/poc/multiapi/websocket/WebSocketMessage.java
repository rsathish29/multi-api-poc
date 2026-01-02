package com.poc.multiapi.websocket;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Generic WebSocket message wrapper.
 * All WebSocket messages are wrapped in this format for consistency.
 * 
 * @param <T> The type of payload
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WebSocketMessage<T> {
    
    /**
     * Message type/event name.
     * Examples: PRODUCT_CREATED, PRODUCT_UPDATED, PRODUCT_DELETED, ERROR
     */
    private String type;
    
    /**
     * The actual payload data.
     */
    private T payload;
    
    /**
     * Human-readable message.
     */
    private String message;
    
    /**
     * Timestamp of when the message was created.
     */
    @Builder.Default
    private LocalDateTime timestamp = LocalDateTime.now();
}

