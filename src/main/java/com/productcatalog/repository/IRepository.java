package com.productcatalog.repository;

import java.util.List;
import java.util.Optional;

/**
 * Generic repository interface defining standard CRUD operations.
 * Abstracts the data source from domain objects.
 *
 * @param <T>  the entity type
 * @param <ID> the primary key type
 */
public interface IRepository<T, ID> {

    Optional<T> findById(ID id);

    List<T> findAll(int skip, int limit);

    long count();

    T save(T entity);

    T update(T entity);

    void deleteById(ID id);
}
