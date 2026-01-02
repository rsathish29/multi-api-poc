package com.poc.multiapi;

import com.poc.multiapi.model.Product;
import com.poc.multiapi.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

/**
 * Data initializer to populate the database with sample products on startup.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {

    private final ProductRepository productRepository;

    @Override
    public void run(String... args) {
        log.info("Initializing sample data...");

        List<Product> products = List.of(
                Product.builder()
                        .name("MacBook Pro 16\"")
                        .description("Apple MacBook Pro with M3 Pro chip, 18GB RAM, 512GB SSD")
                        .price(new BigDecimal("2499.00"))
                        .category("Electronics")
                        .build(),
                Product.builder()
                        .name("iPhone 15 Pro")
                        .description("Apple iPhone 15 Pro with A17 Pro chip, 256GB")
                        .price(new BigDecimal("999.00"))
                        .category("Electronics")
                        .build(),
                Product.builder()
                        .name("Sony WH-1000XM5")
                        .description("Premium noise-canceling wireless headphones")
                        .price(new BigDecimal("349.99"))
                        .category("Electronics")
                        .build(),
                Product.builder()
                        .name("Herman Miller Aeron Chair")
                        .description("Ergonomic office chair with PostureFit SL")
                        .price(new BigDecimal("1395.00"))
                        .category("Furniture")
                        .build(),
                Product.builder()
                        .name("Standing Desk Pro")
                        .description("Electric height-adjustable standing desk, 60x30 inches")
                        .price(new BigDecimal("699.00"))
                        .category("Furniture")
                        .build(),
                Product.builder()
                        .name("The Pragmatic Programmer")
                        .description("Classic software development book by David Thomas and Andrew Hunt")
                        .price(new BigDecimal("49.99"))
                        .category("Books")
                        .build(),
                Product.builder()
                        .name("Mechanical Keyboard")
                        .description("Custom mechanical keyboard with Cherry MX switches")
                        .price(new BigDecimal("199.00"))
                        .category("Electronics")
                        .build()
        );

        productRepository.saveAll(products);
        log.info("Sample data initialized: {} products created", products.size());
    }
}

