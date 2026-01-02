package com.poc.multiapi.rest;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.poc.multiapi.dto.ProductResponse;
import com.poc.multiapi.service.ProductService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Streaming REST Controller demonstrating different streaming techniques.
 * 
 * This controller shows:
 * 1. Server-Sent Events (SSE) - For real-time server-to-client streaming
 * 2. StreamingResponseBody - For streaming large responses
 * 3. NDJSON streaming - Newline-delimited JSON for efficient parsing
 * 
 * KEY CONCEPTS:
 * - Connection reuse: The TCP connection stays open during streaming
 * - Backpressure: Server controls the flow rate
 * - Memory efficiency: Data is sent in chunks, not buffered entirely
 * 
 * Endpoints:
 * - GET /api/stream/products/sse         - SSE stream of all products
 * - GET /api/stream/products/ndjson      - NDJSON stream of all products
 * - GET /api/stream/prices               - Real-time price feed (SSE)
 * - GET /api/stream/prices/subscribe     - Subscribe to price updates
 */
@RestController
@RequestMapping("/api/stream")
@RequiredArgsConstructor
@Slf4j
@CrossOrigin(origins = "*")
public class StreamingRestController {

    private final ProductService productService;
    private final ObjectMapper objectMapper;
    
    // Thread pool for async SSE operations
    private final ExecutorService executor = Executors.newCachedThreadPool();
    
    // List of active SSE subscribers for price updates
    private final CopyOnWriteArrayList<SseEmitter> priceSubscribers = new CopyOnWriteArrayList<>();

    // ==================== SERVER-SENT EVENTS (SSE) ====================
    
    /**
     * Stream all products using Server-Sent Events (SSE).
     * 
     * SSE keeps the connection open and sends events as they become available.
     * Each product is sent as a separate event with a delay to demonstrate streaming.
     * 
     * Test with:
     *   curl -N http://localhost:8080/api/stream/products/sse
     * 
     * Or in browser console:
     *   const eventSource = new EventSource('http://localhost:8080/api/stream/products/sse');
     *   eventSource.onmessage = (e) => console.log(JSON.parse(e.data));
     *   eventSource.addEventListener('product', (e) => console.log('Product:', JSON.parse(e.data)));
     *   eventSource.addEventListener('complete', (e) => { console.log('Done!'); eventSource.close(); });
     */
    @GetMapping(value = "/products/sse", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter streamProductsSSE() {
        log.info("SSE: Client connected to /api/stream/products/sse");
        
        // Create SSE emitter with 60 second timeout
        SseEmitter emitter = new SseEmitter(60_000L);
        
        // Handle client disconnect
        emitter.onCompletion(() -> log.info("SSE: Client disconnected (completed)"));
        emitter.onTimeout(() -> log.info("SSE: Connection timed out"));
        emitter.onError(e -> log.error("SSE: Error occurred", e));
        
        // Stream products asynchronously
        executor.execute(() -> {
            try {
                List<ProductResponse> products = productService.getAllProducts();
                
                // Send initial event
                emitter.send(SseEmitter.event()
                        .name("start")
                        .data(Map.of(
                                "message", "Starting product stream",
                                "totalProducts", products.size(),
                                "timestamp", LocalDateTime.now().toString()
                        )));
                
                // Stream each product with a delay to demonstrate streaming
                int count = 0;
                for (ProductResponse product : products) {
                    count++;
                    
                    // Simulate processing time (demonstrates connection reuse)
                    Thread.sleep(500);
                    
                    // Send product as SSE event
                    emitter.send(SseEmitter.event()
                            .id(String.valueOf(product.getId()))
                            .name("product")
                            .data(objectMapper.writeValueAsString(product)));
                    
                    log.info("SSE: Sent product {}/{}: {}", count, products.size(), product.getName());
                }
                
                // Send completion event
                emitter.send(SseEmitter.event()
                        .name("complete")
                        .data(Map.of(
                                "message", "Stream completed",
                                "totalSent", count,
                                "timestamp", LocalDateTime.now().toString()
                        )));
                
                emitter.complete();
                log.info("SSE: Stream completed successfully");
                
            } catch (IOException e) {
                log.error("SSE: IO error while streaming", e);
                emitter.completeWithError(e);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                log.error("SSE: Interrupted while streaming", e);
                emitter.completeWithError(e);
            }
        });
        
        return emitter;
    }

    // ==================== NDJSON STREAMING ====================
    
    /**
     * Stream products as Newline-Delimited JSON (NDJSON).
     * 
     * NDJSON format: Each JSON object is on a separate line.
     * This allows clients to parse each line independently without
     * waiting for the entire response.
     * 
     * Benefits:
     * - Memory efficient (no buffering entire response)
     * - Easy to parse incrementally
     * - Connection stays open during streaming
     * 
     * Test with:
     *   curl -N http://localhost:8080/api/stream/products/ndjson
     */
    @GetMapping(value = "/products/ndjson", produces = "application/x-ndjson")
    public ResponseEntity<StreamingResponseBody> streamProductsNDJSON() {
        log.info("NDJSON: Client connected to /api/stream/products/ndjson");
        
        StreamingResponseBody responseBody = outputStream -> {
            try (Writer writer = new OutputStreamWriter(outputStream, StandardCharsets.UTF_8)) {
                List<ProductResponse> products = productService.getAllProducts();
                
                log.info("NDJSON: Starting stream of {} products", products.size());
                
                for (ProductResponse product : products) {
                    // Write JSON + newline
                    String json = objectMapper.writeValueAsString(product);
                    writer.write(json);
                    writer.write("\n");
                    writer.flush(); // Flush to send immediately
                    
                    // Simulate processing delay
                    Thread.sleep(300);
                    
                    log.info("NDJSON: Sent product: {}", product.getName());
                }
                
                log.info("NDJSON: Stream completed");
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                log.error("NDJSON: Interrupted", e);
            }
        };
        
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("application/x-ndjson"))
                .body(responseBody);
    }

    // ==================== REAL-TIME PRICE FEED ====================
    
    /**
     * Simulated real-time price feed using SSE.
     * 
     * This demonstrates a continuous stream of data (like a stock ticker).
     * Prices are randomly updated every second for 30 seconds.
     * 
     * Test with:
     *   curl -N http://localhost:8080/api/stream/prices
     */
    @GetMapping(value = "/prices", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter streamPrices(@RequestParam(defaultValue = "30") int durationSeconds) {
        log.info("Price Feed: Client connected, duration: {}s", durationSeconds);
        
        SseEmitter emitter = new SseEmitter((durationSeconds + 5) * 1000L);
        Random random = new Random();
        
        emitter.onCompletion(() -> log.info("Price Feed: Client disconnected"));
        emitter.onTimeout(() -> log.info("Price Feed: Timed out"));
        
        executor.execute(() -> {
            try {
                List<ProductResponse> products = productService.getAllProducts();
                
                // Send initial prices
                emitter.send(SseEmitter.event()
                        .name("init")
                        .data(Map.of("message", "Price feed started", "products", products.size())));
                
                // Stream price updates
                for (int i = 0; i < durationSeconds; i++) {
                    Thread.sleep(1000);
                    
                    // Pick a random product and update its price
                    ProductResponse product = products.get(random.nextInt(products.size()));
                    
                    // Simulate price change (-5% to +5%)
                    double changePercent = (random.nextDouble() - 0.5) * 0.1;
                    BigDecimal newPrice = product.getPrice()
                            .multiply(BigDecimal.valueOf(1 + changePercent))
                            .setScale(2, RoundingMode.HALF_UP);
                    
                    Map<String, Object> priceUpdate = Map.of(
                            "productId", product.getId(),
                            "productName", product.getName(),
                            "oldPrice", product.getPrice(),
                            "newPrice", newPrice,
                            "change", changePercent * 100,
                            "timestamp", LocalDateTime.now().toString()
                    );
                    
                    emitter.send(SseEmitter.event()
                            .name("price-update")
                            .data(objectMapper.writeValueAsString(priceUpdate)));
                    
                    log.info("Price Feed: {} price {} -> {}", 
                            product.getName(), product.getPrice(), newPrice);
                }
                
                emitter.send(SseEmitter.event()
                        .name("complete")
                        .data(Map.of("message", "Price feed ended")));
                
                emitter.complete();
                
            } catch (IOException | InterruptedException e) {
                log.error("Price Feed: Error", e);
                emitter.completeWithError(e);
            }
        });
        
        return emitter;
    }

    // ==================== SUBSCRIBE/PUBLISH PATTERN ====================
    
    /**
     * Subscribe to price updates (pub/sub pattern).
     * 
     * Multiple clients can subscribe to this endpoint.
     * When publishPriceUpdate() is called, all subscribers receive the update.
     * 
     * Test with multiple terminals:
     *   Terminal 1: curl -N http://localhost:8080/api/stream/prices/subscribe
     *   Terminal 2: curl -N http://localhost:8080/api/stream/prices/subscribe
     *   Terminal 3: curl -X POST "http://localhost:8080/api/stream/prices/publish?productId=1&newPrice=999.99"
     */
    @GetMapping(value = "/prices/subscribe", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter subscribeToPriceUpdates() {
        log.info("Subscribe: New client subscribing to price updates");
        
        SseEmitter emitter = new SseEmitter(Long.MAX_VALUE); // No timeout
        priceSubscribers.add(emitter);
        
        emitter.onCompletion(() -> {
            priceSubscribers.remove(emitter);
            log.info("Subscribe: Client unsubscribed. Active subscribers: {}", priceSubscribers.size());
        });
        
        emitter.onTimeout(() -> {
            priceSubscribers.remove(emitter);
            log.info("Subscribe: Client timed out");
        });
        
        emitter.onError(e -> {
            priceSubscribers.remove(emitter);
            log.error("Subscribe: Error", e);
        });
        
        // Send welcome message
        try {
            emitter.send(SseEmitter.event()
                    .name("subscribed")
                    .data(Map.of(
                            "message", "Successfully subscribed to price updates",
                            "activeSubscribers", priceSubscribers.size()
                    )));
        } catch (IOException e) {
            log.error("Subscribe: Failed to send welcome message", e);
        }
        
        log.info("Subscribe: Active subscribers: {}", priceSubscribers.size());
        return emitter;
    }

    /**
     * Publish a price update to all subscribers.
     * 
     * Test:
     *   curl -X POST "http://localhost:8080/api/stream/prices/publish?productId=1&newPrice=999.99"
     */
    @PostMapping("/prices/publish")
    public ResponseEntity<Map<String, Object>> publishPriceUpdate(
            @RequestParam Long productId,
            @RequestParam BigDecimal newPrice) {
        
        log.info("Publish: Price update for product {} -> {}", productId, newPrice);
        
        return productService.getProduct(productId)
                .map(product -> {
                    Map<String, Object> update = Map.of(
                            "productId", productId,
                            "productName", product.getName(),
                            "oldPrice", product.getPrice(),
                            "newPrice", newPrice,
                            "timestamp", LocalDateTime.now().toString()
                    );
                    
                    // Broadcast to all subscribers
                    int successCount = 0;
                    for (SseEmitter emitter : priceSubscribers) {
                        try {
                            emitter.send(SseEmitter.event()
                                    .name("price-update")
                                    .data(objectMapper.writeValueAsString(update)));
                            successCount++;
                        } catch (IOException e) {
                            log.warn("Publish: Failed to send to subscriber", e);
                            priceSubscribers.remove(emitter);
                        }
                    }
                    
                    log.info("Publish: Sent to {}/{} subscribers", successCount, priceSubscribers.size());
                    
                    return ResponseEntity.ok(Map.of(
                            "status", "published",
                            "subscribersNotified", successCount,
                            "update", update
                    ));
                })
                .orElse(ResponseEntity.notFound().build());
    }

    // ==================== CHUNKED TRANSFER DEMO ====================
    
    /**
     * Demonstrates chunked transfer encoding with large data.
     * 
     * This endpoint generates a large amount of data and streams it
     * using chunked transfer encoding. The connection stays open
     * while data is being sent.
     * 
     * Test with:
     *   curl -v http://localhost:8080/api/stream/large-data?lines=100
     * 
     * Look for "Transfer-Encoding: chunked" in the response headers.
     */
    @GetMapping(value = "/large-data", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<StreamingResponseBody> streamLargeData(
            @RequestParam(defaultValue = "50") int lines) {
        
        log.info("Large Data: Streaming {} lines", lines);
        
        StreamingResponseBody body = outputStream -> {
            try (Writer writer = new OutputStreamWriter(outputStream, StandardCharsets.UTF_8)) {
                writer.write("[\n");
                
                for (int i = 0; i < lines; i++) {
                    if (i > 0) writer.write(",\n");
                    
                    Map<String, Object> record = Map.of(
                            "lineNumber", i + 1,
                            "timestamp", LocalDateTime.now().toString(),
                            "data", "This is line " + (i + 1) + " of " + lines,
                            "randomValue", Math.random()
                    );
                    
                    writer.write("  " + objectMapper.writeValueAsString(record));
                    writer.flush();
                    
                    // Simulate processing
                    Thread.sleep(100);
                }
                
                writer.write("\n]");
                writer.flush();
                
                log.info("Large Data: Completed {} lines", lines);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        };
        
        return ResponseEntity.ok()
                .header("X-Stream-Info", "Chunked transfer demo")
                .body(body);
    }
}

