package com.productcatalog.repository;

import com.productcatalog.model.Product;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * Product-specific repository interface.
 * Extends generic CRUD with advanced search capabilities.
 */
public interface IProductRepository extends IRepository<Product, UUID> {

    /**
     * Advanced search with optional filters and pagination.
     *
     * @param keyword     search term for name/description (nullable)
     * @param categoryIds filter by category IDs (nullable/empty)
     * @param minPrice    minimum price filter (nullable)
     * @param maxPrice    maximum price filter (nullable)
     * @param skip        number of results to skip
     * @param limit       max results to return
     * @return list of matching products
     */
    List<Product> search(String keyword, List<UUID> categoryIds,
                         BigDecimal minPrice, BigDecimal maxPrice,
                         int skip, int limit);

    /**
     * Count results matching the search criteria.
     */
    long searchCount(String keyword, List<UUID> categoryIds,
                     BigDecimal minPrice, BigDecimal maxPrice);
}
