package com.productcatalog.unitofwork;

import com.productcatalog.repository.ICategoryRepository;
import com.productcatalog.repository.IProductRepository;

/**
 * Unit of Work interface for managing transactions across multiple repositories.
 * Ensures atomicity of operations spanning products and categories.
 */
public interface IUnitOfWork extends AutoCloseable {

    IProductRepository getProductRepository();

    ICategoryRepository getCategoryRepository();

    void begin();

    void commit();

    void rollback();

    @Override
    void close();
}
