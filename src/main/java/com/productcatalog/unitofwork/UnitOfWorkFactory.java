package com.productcatalog.unitofwork;

import jakarta.persistence.EntityManagerFactory;
import org.springframework.stereotype.Component;

/**
 * Factory for creating JpaUnitOfWork instances.
 * Each call creates a new UoW with its own EntityManager, 
 * ensuring request-scoped transaction management.
 */
@Component
public class UnitOfWorkFactory {

    private final EntityManagerFactory entityManagerFactory;

    public UnitOfWorkFactory(EntityManagerFactory entityManagerFactory) {
        this.entityManagerFactory = entityManagerFactory;
    }

    public IUnitOfWork create() {
        return new JpaUnitOfWork(entityManagerFactory.createEntityManager());
    }
}
