package com.poc.multiapi.service;

import com.poc.multiapi.dto.ProductRequest;
import com.poc.multiapi.dto.ProductResponse;
import com.poc.multiapi.model.Product;
import com.poc.multiapi.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Service layer for Product operations.
 * This service is used by all API types (REST, gRPC, GraphQL, WebSocket).
 */
@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class ProductService {

    private final ProductRepository productRepository;

    /**
     * Create a new product.
     */
    public ProductResponse createProduct(ProductRequest request) {
        log.info("Creating new product: {}", request.getName());
        
        Product product = Product.builder()
                .name(request.getName())
                .description(request.getDescription())
                .price(request.getPrice())
                .category(request.getCategory())
                .build();
        
        Product savedProduct = productRepository.save(product);
        log.info("Product created with ID: {}", savedProduct.getId());
        
        return ProductResponse.fromEntity(savedProduct);
    }

    /**
     * Get a product by ID.
     */
    @Transactional(readOnly = true)
    public Optional<ProductResponse> getProduct(Long id) {
        log.info("Fetching product with ID: {}", id);
        return productRepository.findById(id)
                .map(ProductResponse::fromEntity);
    }

    /**
     * Get a product entity by ID (for internal use).
     */
    @Transactional(readOnly = true)
    public Optional<Product> getProductEntity(Long id) {
        return productRepository.findById(id);
    }

    /**
     * Get all products.
     */
    @Transactional(readOnly = true)
    public List<ProductResponse> getAllProducts() {
        log.info("Fetching all products");
        return productRepository.findAll().stream()
                .map(ProductResponse::fromEntity)
                .collect(Collectors.toList());
    }

    /**
     * Get all product entities (for streaming).
     */
    @Transactional(readOnly = true)
    public List<Product> getAllProductEntities() {
        return productRepository.findAll();
    }

    /**
     * Get products by category.
     */
    @Transactional(readOnly = true)
    public List<ProductResponse> getProductsByCategory(String category) {
        log.info("Fetching products by category: {}", category);
        return productRepository.findByCategory(category).stream()
                .map(ProductResponse::fromEntity)
                .collect(Collectors.toList());
    }

    /**
     * Search products by name.
     */
    @Transactional(readOnly = true)
    public List<ProductResponse> searchProducts(String name) {
        log.info("Searching products by name: {}", name);
        return productRepository.findByNameContainingIgnoreCase(name).stream()
                .map(ProductResponse::fromEntity)
                .collect(Collectors.toList());
    }

    /**
     * Update an existing product.
     */
    public Optional<ProductResponse> updateProduct(Long id, ProductRequest request) {
        log.info("Updating product with ID: {}", id);
        
        return productRepository.findById(id)
                .map(product -> {
                    product.setName(request.getName());
                    product.setDescription(request.getDescription());
                    product.setPrice(request.getPrice());
                    product.setCategory(request.getCategory());
                    
                    Product updatedProduct = productRepository.save(product);
                    log.info("Product updated: {}", updatedProduct.getId());
                    
                    return ProductResponse.fromEntity(updatedProduct);
                });
    }

    /**
     * Delete a product by ID.
     */
    public boolean deleteProduct(Long id) {
        log.info("Deleting product with ID: {}", id);
        
        if (productRepository.existsById(id)) {
            productRepository.deleteById(id);
            log.info("Product deleted: {}", id);
            return true;
        }
        
        log.warn("Product not found for deletion: {}", id);
        return false;
    }

    /**
     * Check if a product exists.
     */
    @Transactional(readOnly = true)
    public boolean existsById(Long id) {
        return productRepository.existsById(id);
    }
}

