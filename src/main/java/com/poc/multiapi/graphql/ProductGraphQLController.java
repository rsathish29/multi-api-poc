package com.poc.multiapi.graphql;

import com.poc.multiapi.dto.ProductRequest;
import com.poc.multiapi.dto.ProductResponse;
import com.poc.multiapi.service.ProductService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * GraphQL Controller for Product operations.
 * Demonstrates GraphQL queries and mutations.
 * 
 * Queries:
 * - products: Get all products
 * - product(id): Get a product by ID
 * - searchProducts(name): Search products by name
 * - productsByCategory(category): Get products by category
 * 
 * Mutations:
 * - createProduct(input): Create a new product
 * - updateProduct(id, input): Update a product
 * - deleteProduct(id): Delete a product
 */
@Controller
@RequiredArgsConstructor
@Slf4j
public class ProductGraphQLController {

    private final ProductService productService;

    // ==================== QUERIES ====================

    /**
     * Query: Get all products.
     * 
     * GraphQL Query:
     * query {
     *   products {
     *     id
     *     name
     *     price
     *   }
     * }
     */
    @QueryMapping
    public List<ProductResponse> products() {
        log.info("GraphQL Query: products");
        return productService.getAllProducts();
    }

    /**
     * Query: Get a product by ID.
     * 
     * GraphQL Query:
     * query {
     *   product(id: "1") {
     *     id
     *     name
     *     description
     *     price
     *     category
     *   }
     * }
     */
    @QueryMapping
    public ProductResponse product(@Argument Long id) {
        log.info("GraphQL Query: product(id: {})", id);
        return productService.getProduct(id).orElse(null);
    }

    /**
     * Query: Search products by name.
     * 
     * GraphQL Query:
     * query {
     *   searchProducts(name: "laptop") {
     *     id
     *     name
     *     price
     *   }
     * }
     */
    @QueryMapping
    public List<ProductResponse> searchProducts(@Argument String name) {
        log.info("GraphQL Query: searchProducts(name: {})", name);
        return productService.searchProducts(name);
    }

    /**
     * Query: Get products by category.
     * 
     * GraphQL Query:
     * query {
     *   productsByCategory(category: "Electronics") {
     *     id
     *     name
     *     price
     *   }
     * }
     */
    @QueryMapping
    public List<ProductResponse> productsByCategory(@Argument String category) {
        log.info("GraphQL Query: productsByCategory(category: {})", category);
        return productService.getProductsByCategory(category);
    }

    // ==================== MUTATIONS ====================

    /**
     * Mutation: Create a new product.
     * 
     * GraphQL Mutation:
     * mutation {
     *   createProduct(input: {
     *     name: "New Product"
     *     description: "A great product"
     *     price: 99.99
     *     category: "Electronics"
     *   }) {
     *     id
     *     name
     *     price
     *     createdAt
     *   }
     * }
     */
    @MutationMapping
    public ProductResponse createProduct(@Argument Map<String, Object> input) {
        log.info("GraphQL Mutation: createProduct");
        
        ProductRequest request = ProductRequest.builder()
                .name((String) input.get("name"))
                .description((String) input.get("description"))
                .price(toBigDecimal(input.get("price")))
                .category((String) input.get("category"))
                .build();
        
        return productService.createProduct(request);
    }

    /**
     * Mutation: Update an existing product.
     * 
     * GraphQL Mutation:
     * mutation {
     *   updateProduct(id: "1", input: {
     *     name: "Updated Product"
     *     description: "Updated description"
     *     price: 149.99
     *     category: "Electronics"
     *   }) {
     *     id
     *     name
     *     price
     *     updatedAt
     *   }
     * }
     */
    @MutationMapping
    public ProductResponse updateProduct(@Argument Long id, @Argument Map<String, Object> input) {
        log.info("GraphQL Mutation: updateProduct(id: {})", id);
        
        ProductRequest request = ProductRequest.builder()
                .name((String) input.get("name"))
                .description((String) input.get("description"))
                .price(toBigDecimal(input.get("price")))
                .category((String) input.get("category"))
                .build();
        
        return productService.updateProduct(id, request).orElse(null);
    }

    /**
     * Mutation: Delete a product.
     * 
     * GraphQL Mutation:
     * mutation {
     *   deleteProduct(id: "1") {
     *     success
     *     message
     *   }
     * }
     */
    @MutationMapping
    public DeleteResponse deleteProduct(@Argument Long id) {
        log.info("GraphQL Mutation: deleteProduct(id: {})", id);
        
        boolean deleted = productService.deleteProduct(id);
        
        return new DeleteResponse(
                deleted,
                deleted ? "Product deleted successfully" : "Product not found"
        );
    }

    /**
     * Helper method to convert Object to BigDecimal.
     */
    private BigDecimal toBigDecimal(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof BigDecimal) {
            return (BigDecimal) value;
        }
        if (value instanceof Number) {
            return BigDecimal.valueOf(((Number) value).doubleValue());
        }
        return new BigDecimal(value.toString());
    }

    /**
     * Inner class for delete response.
     */
    public record DeleteResponse(boolean success, String message) {}
}

