package com.productcatalog.unitofwork;

import com.productcatalog.repository.ICategoryRepository;
import com.productcatalog.repository.IProductRepository;
import com.productcatalog.repository.impl.CategoryRepositoryImpl;
import com.productcatalog.repository.impl.ProductRepositoryImpl;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;

/**
 * JPA-based Unit of Work implementation.
 * Manages EntityManager lifecycle and transactions.
 * Provides repository instances scoped to the same EntityManager/transaction.
 */
public class JpaUnitOfWork implements IUnitOfWork {

    private final EntityManager entityManager;
    private EntityTransaction transaction;
    private IProductRepository productRepository;
    private ICategoryRepository categoryRepository;

    public JpaUnitOfWork(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public IProductRepository getProductRepository() {
        if (productRepository == null) {
            productRepository = new ProductRepositoryImpl(entityManager);
        }
        return productRepository;
    }

    @Override
    public ICategoryRepository getCategoryRepository() {
        if (categoryRepository == null) {
            categoryRepository = new CategoryRepositoryImpl(entityManager);
        }
        return categoryRepository;
    }

    @Override
    public void begin() {
        transaction = entityManager.getTransaction();
        transaction.begin();
    }

    @Override
    public void commit() {
        if (transaction != null && transaction.isActive()) {
            transaction.commit();
        }
    }

    @Override
    public void rollback() {
        if (transaction != null && transaction.isActive()) {
            transaction.rollback();
        }
    }

    @Override
    public void close() {
        if (entityManager != null && entityManager.isOpen()) {
            entityManager.close();
        }
    }
}
