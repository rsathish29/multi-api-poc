package com.poc.multiapi.websocket;

import com.poc.multiapi.dto.ProductRequest;
import com.poc.multiapi.dto.ProductResponse;
import com.poc.multiapi.service.ProductService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

import java.util.List;

/**
 * WebSocket Controller for real-time Product operations.
 * Uses STOMP protocol over WebSocket.
 * 
 * Client destinations (send to):
 * - /app/products/create    - Create a new product
 * - /app/products/update    - Update a product
 * - /app/products/delete    - Delete a product
 * - /app/products/list      - Request all products
 * - /app/products/get       - Request a specific product
 * 
 * Server destinations (subscribe to):
 * - /topic/products         - Receive all product notifications
 * - /topic/products/created - Receive product creation notifications
 * - /topic/products/updated - Receive product update notifications
 * - /topic/products/deleted - Receive product deletion notifications
 */
@Controller
@RequiredArgsConstructor
@Slf4j
public class ProductWebSocketController {

    private final ProductService productService;
    private final SimpMessagingTemplate messagingTemplate;

    /**
     * Handle product creation requests.
     * Client sends to: /app/products/create
     * Broadcasts to: /topic/products/created
     */
    @MessageMapping("/products/create")
    @SendTo("/topic/products/created")
    public WebSocketMessage<ProductResponse> createProduct(@Payload ProductRequest request) {
        log.info("WebSocket: Create product request received: {}", request.getName());
        
        ProductResponse created = productService.createProduct(request);
        
        return WebSocketMessage.<ProductResponse>builder()
                .type("PRODUCT_CREATED")
                .payload(created)
                .message("Product created successfully")
                .build();
    }

    /**
     * Handle product update requests.
     * Client sends to: /app/products/update
     * Broadcasts to: /topic/products/updated
     */
    @MessageMapping("/products/update")
    @SendTo("/topic/products/updated")
    public WebSocketMessage<ProductResponse> updateProduct(@Payload UpdateRequest request) {
        log.info("WebSocket: Update product request received for ID: {}", request.getId());
        
        return productService.updateProduct(request.getId(), request.getProduct())
                .map(updated -> WebSocketMessage.<ProductResponse>builder()
                        .type("PRODUCT_UPDATED")
                        .payload(updated)
                        .message("Product updated successfully")
                        .build())
                .orElse(WebSocketMessage.<ProductResponse>builder()
                        .type("ERROR")
                        .payload(null)
                        .message("Product not found with ID: " + request.getId())
                        .build());
    }

    /**
     * Handle product deletion requests.
     * Client sends to: /app/products/delete
     * Broadcasts to: /topic/products/deleted
     */
    @MessageMapping("/products/delete")
    @SendTo("/topic/products/deleted")
    public WebSocketMessage<Long> deleteProduct(@Payload DeleteRequest request) {
        log.info("WebSocket: Delete product request received for ID: {}", request.getId());
        
        boolean deleted = productService.deleteProduct(request.getId());
        
        return WebSocketMessage.<Long>builder()
                .type(deleted ? "PRODUCT_DELETED" : "ERROR")
                .payload(request.getId())
                .message(deleted ? "Product deleted successfully" : "Product not found")
                .build();
    }

    /**
     * Handle list all products requests.
     * Client sends to: /app/products/list
     * Responds to: /topic/products/list
     */
    @MessageMapping("/products/list")
    @SendTo("/topic/products/list")
    public WebSocketMessage<List<ProductResponse>> listProducts() {
        log.info("WebSocket: List products request received");
        
        List<ProductResponse> products = productService.getAllProducts();
        
        return WebSocketMessage.<List<ProductResponse>>builder()
                .type("PRODUCT_LIST")
                .payload(products)
                .message("Found " + products.size() + " products")
                .build();
    }

    /**
     * Handle get product by ID request.
     * Client sends to: /app/products/get
     * Responds to: /topic/products/details
     */
    @MessageMapping("/products/get")
    @SendTo("/topic/products/details")
    public WebSocketMessage<ProductResponse> getProduct(@Payload GetRequest request) {
        log.info("WebSocket: Get product request received for ID: {}", request.getId());
        
        return productService.getProduct(request.getId())
                .map(product -> WebSocketMessage.<ProductResponse>builder()
                        .type("PRODUCT_DETAILS")
                        .payload(product)
                        .message("Product found")
                        .build())
                .orElse(WebSocketMessage.<ProductResponse>builder()
                        .type("ERROR")
                        .payload(null)
                        .message("Product not found with ID: " + request.getId())
                        .build());
    }

    /**
     * Broadcast a product event to all subscribers.
     * This method can be called from other services to notify clients.
     */
    public void broadcastProductEvent(String eventType, Object payload) {
        log.info("WebSocket: Broadcasting event: {}", eventType);
        
        WebSocketMessage<Object> message = WebSocketMessage.<Object>builder()
                .type(eventType)
                .payload(payload)
                .message("Event: " + eventType)
                .build();
        
        messagingTemplate.convertAndSend("/topic/products", message);
    }

    // ==================== Request DTOs ====================

    /**
     * Request DTO for update operation.
     */
    @lombok.Data
    public static class UpdateRequest {
        private Long id;
        private ProductRequest product;
    }

    /**
     * Request DTO for delete operation.
     */
    @lombok.Data
    public static class DeleteRequest {
        private Long id;
    }

    /**
     * Request DTO for get operation.
     */
    @lombok.Data
    public static class GetRequest {
        private Long id;
    }
}

