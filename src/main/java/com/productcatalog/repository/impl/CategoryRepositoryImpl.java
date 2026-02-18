package com.productcatalog.repository.impl;

import com.productcatalog.model.Category;
import com.productcatalog.repository.ICategoryRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Concrete implementation of ICategoryRepository using JPA EntityManager.
 */
public class CategoryRepositoryImpl implements ICategoryRepository {

    private final EntityManager entityManager;

    public CategoryRepositoryImpl(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public Optional<Category> findById(UUID id) {
        Category category = entityManager.find(Category.class, id);
        return Optional.ofNullable(category);
    }

    @Override
    public List<Category> findAll(int skip, int limit) {
        TypedQuery<Category> query = entityManager
                .createQuery("SELECT c FROM Category c ORDER BY c.name ASC", Category.class);
        query.setFirstResult(skip);
        query.setMaxResults(limit);
        return query.getResultList();
    }

    @Override
    public long count() {
        TypedQuery<Long> query = entityManager
                .createQuery("SELECT COUNT(c) FROM Category c", Long.class);
        return query.getSingleResult();
    }

    @Override
    public Category save(Category entity) {
        entityManager.persist(entity);
        return entity;
    }

    @Override
    public Category update(Category entity) {
        return entityManager.merge(entity);
    }

    @Override
    public void deleteById(UUID id) {
        Category category = entityManager.find(Category.class, id);
        if (category != null) {
            entityManager.remove(category);
        }
    }

    @Override
    public Optional<Category> findByName(String name) {
        TypedQuery<Category> query = entityManager
                .createQuery("SELECT c FROM Category c WHERE c.name = :name", Category.class);
        query.setParameter("name", name);
        List<Category> results = query.getResultList();
        return results.isEmpty() ? Optional.empty() : Optional.of(results.get(0));
    }
}
