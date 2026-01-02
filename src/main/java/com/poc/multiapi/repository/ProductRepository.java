package com.poc.multiapi.repository;

import com.poc.multiapi.model.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repository interface for Product entity.
 * Provides standard CRUD operations and custom query methods.
 */
@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {

    /**
     * Find products by category.
     */
    List<Product> findByCategory(String category);

    /**
     * Find products by name containing the given string (case-insensitive).
     */
    List<Product> findByNameContainingIgnoreCase(String name);

    /**
     * Find products by category ordered by price ascending.
     */
    List<Product> findByCategoryOrderByPriceAsc(String category);
}

