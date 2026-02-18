package com.productcatalog.repository;

import com.productcatalog.model.Category;

import java.util.Optional;
import java.util.UUID;

/**
 * Category-specific repository interface.
 */
public interface ICategoryRepository extends IRepository<Category, UUID> {

    Optional<Category> findByName(String name);
}
