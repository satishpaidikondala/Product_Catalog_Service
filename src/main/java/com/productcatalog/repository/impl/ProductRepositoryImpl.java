package com.productcatalog.repository.impl;

import com.productcatalog.model.Product;
import com.productcatalog.repository.IProductRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import jakarta.persistence.criteria.*;

import java.math.BigDecimal;
import java.util.*;

/**
 * Concrete implementation of IProductRepository using JPA EntityManager.
 * Uses Criteria API for dynamic search query building.
 */
public class ProductRepositoryImpl implements IProductRepository {

    private final EntityManager entityManager;

    public ProductRepositoryImpl(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public Optional<Product> findById(UUID id) {
        Product product = entityManager.find(Product.class, id);
        return Optional.ofNullable(product);
    }

    @Override
    public List<Product> findAll(int skip, int limit) {
        TypedQuery<Product> query = entityManager
                .createQuery("SELECT DISTINCT p FROM Product p LEFT JOIN FETCH p.categories ORDER BY p.createdAt DESC", Product.class);
        query.setFirstResult(skip);
        query.setMaxResults(limit);
        return query.getResultList();
    }

    @Override
    public long count() {
        TypedQuery<Long> query = entityManager
                .createQuery("SELECT COUNT(p) FROM Product p", Long.class);
        return query.getSingleResult();
    }

    @Override
    public Product save(Product entity) {
        entityManager.persist(entity);
        return entity;
    }

    @Override
    public Product update(Product entity) {
        return entityManager.merge(entity);
    }

    @Override
    public void deleteById(UUID id) {
        Product product = entityManager.find(Product.class, id);
        if (product != null) {
            product.getCategories().clear();
            entityManager.remove(product);
        }
    }

    @Override
    public List<Product> search(String keyword, List<UUID> categoryIds,
                                BigDecimal minPrice, BigDecimal maxPrice,
                                int skip, int limit) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<Product> cq = cb.createQuery(Product.class);
        Root<Product> root = cq.from(Product.class);
        root.fetch("categories", JoinType.LEFT);

        List<Predicate> predicates = buildSearchPredicates(cb, root, keyword, categoryIds, minPrice, maxPrice);

        cq.select(root).distinct(true);
        if (!predicates.isEmpty()) {
            cq.where(cb.and(predicates.toArray(new Predicate[0])));
        }
        cq.orderBy(cb.desc(root.get("createdAt")));

        TypedQuery<Product> query = entityManager.createQuery(cq);
        query.setFirstResult(skip);
        query.setMaxResults(limit);
        return query.getResultList();
    }

    @Override
    public long searchCount(String keyword, List<UUID> categoryIds,
                            BigDecimal minPrice, BigDecimal maxPrice) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<Long> cq = cb.createQuery(Long.class);
        Root<Product> root = cq.from(Product.class);

        List<Predicate> predicates = buildSearchPredicates(cb, root, keyword, categoryIds, minPrice, maxPrice);

        cq.select(cb.countDistinct(root));
        if (!predicates.isEmpty()) {
            cq.where(cb.and(predicates.toArray(new Predicate[0])));
        }

        return entityManager.createQuery(cq).getSingleResult();
    }

    /**
     * Dynamically builds search predicates based on non-null parameters.
     */
    private List<Predicate> buildSearchPredicates(CriteriaBuilder cb, Root<Product> root,
                                                   String keyword, List<UUID> categoryIds,
                                                   BigDecimal minPrice, BigDecimal maxPrice) {
        List<Predicate> predicates = new ArrayList<>();

        // Keyword search on name and description (case-insensitive)
        if (keyword != null && !keyword.isBlank()) {
            String pattern = "%" + keyword.toLowerCase() + "%";
            Predicate nameLike = cb.like(cb.lower(root.get("name")), pattern);
            Predicate descLike = cb.like(cb.lower(root.get("description")), pattern);
            predicates.add(cb.or(nameLike, descLike));
        }

        // Category filter
        if (categoryIds != null && !categoryIds.isEmpty()) {
            Join<?, ?> categoryJoin = root.join("categories", JoinType.INNER);
            predicates.add(categoryJoin.get("id").in(categoryIds));
        }

        // Price range filters
        if (minPrice != null) {
            predicates.add(cb.greaterThanOrEqualTo(root.get("price"), minPrice));
        }
        if (maxPrice != null) {
            predicates.add(cb.lessThanOrEqualTo(root.get("price"), maxPrice));
        }

        return predicates;
    }
}
