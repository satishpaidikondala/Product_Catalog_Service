package com.productcatalog.service;

import com.productcatalog.dto.*;
import com.productcatalog.exception.DuplicateResourceException;
import com.productcatalog.exception.ResourceNotFoundException;
import com.productcatalog.model.Category;
import com.productcatalog.model.Product;
import com.productcatalog.repository.ICategoryRepository;
import com.productcatalog.repository.IProductRepository;
import com.productcatalog.unitofwork.IUnitOfWork;
import com.productcatalog.unitofwork.UnitOfWorkFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Service layer for Product business logic.
 * All data access is mediated through the Unit of Work pattern,
 * ensuring transactional integrity across repository operations.
 */
@Service
public class ProductService {

    private static final Logger log = LoggerFactory.getLogger(ProductService.class);

    private final UnitOfWorkFactory unitOfWorkFactory;

    public ProductService(UnitOfWorkFactory unitOfWorkFactory) {
        this.unitOfWorkFactory = unitOfWorkFactory;
    }

    /**
     * Creates a new product and optionally assigns it to categories.
     * The product creation and category linking happen atomically within a single transaction.
     *
     * @param dto the product data transfer object with validation
     * @return the created product response
     * @throws ResourceNotFoundException if any category ID is invalid
     * @throws DuplicateResourceException if the SKU already exists
     */
    public ProductResponseDTO createProduct(ProductDTO dto) {
        log.info("Creating product with SKU: {}", dto.getSku());
        try (IUnitOfWork uow = unitOfWorkFactory.create()) {
            uow.begin();
            try {
                IProductRepository productRepo = uow.getProductRepository();
                ICategoryRepository categoryRepo = uow.getCategoryRepository();

                Product product = Product.builder()
                        .name(dto.getName())
                        .description(dto.getDescription())
                        .price(dto.getPrice())
                        .sku(dto.getSku())
                        .build();

                // Link categories atomically within the same transaction
                if (dto.getCategoryIds() != null && !dto.getCategoryIds().isEmpty()) {
                    Set<Category> categories = resolveCategoryIds(categoryRepo, dto.getCategoryIds());
                    product.setCategories(categories);
                }

                Product saved = productRepo.save(product);
                uow.commit();
                log.info("Product created successfully with ID: {}", saved.getId());
                return mapToResponse(saved);
            } catch (Exception e) {
                uow.rollback();
                log.error("Failed to create product with SKU {}: {}", dto.getSku(), e.getMessage());
                if (e instanceof ResourceNotFoundException) throw e;
                if (e instanceof DuplicateResourceException) throw e;
                if (e.getMessage() != null && e.getMessage().toLowerCase().contains("sku")) {
                    throw new DuplicateResourceException("Product with SKU '" + dto.getSku() + "' already exists");
                }
                throw e;
            }
        }
    }

    /**
     * Retrieves a product by its unique identifier.
     *
     * @param id the product UUID
     * @return the product response
     * @throws ResourceNotFoundException if the product does not exist
     */
    public ProductResponseDTO getProductById(UUID id) {
        log.debug("Fetching product by ID: {}", id);
        try (IUnitOfWork uow = unitOfWorkFactory.create()) {
            uow.begin();
            try {
                Product product = uow.getProductRepository().findById(id)
                        .orElseThrow(() -> new ResourceNotFoundException("Product", "id", id));
                // Initialize lazy-loaded categories within the transaction
                product.getCategories().size();
                uow.commit();
                return mapToResponse(product);
            } catch (Exception e) {
                uow.rollback();
                throw e;
            }
        }
    }

    /**
     * Retrieves a paginated list of all products.
     *
     * @param skip number of items to skip (offset)
     * @param limit maximum number of items to return
     * @return paginated search result containing products and total count
     */
    public SearchResultDTO<ProductResponseDTO> getAllProducts(int skip, int limit) {
        validatePagination(skip, limit);
        log.debug("Fetching all products with skip={}, limit={}", skip, limit);
        try (IUnitOfWork uow = unitOfWorkFactory.create()) {
            uow.begin();
            try {
                IProductRepository repo = uow.getProductRepository();
                List<Product> products = repo.findAll(skip, limit);
                long total = repo.count();
                uow.commit();

                List<ProductResponseDTO> items = products.stream()
                        .map(this::mapToResponse)
                        .collect(Collectors.toList());

                return SearchResultDTO.<ProductResponseDTO>builder()
                        .items(items)
                        .total(total)
                        .skip(skip)
                        .limit(limit)
                        .build();
            } catch (Exception e) {
                uow.rollback();
                throw e;
            }
        }
    }

    /**
     * Updates an existing product's details and category assignments.
     * The update and category re-linking happen atomically.
     *
     * @param id  the product UUID
     * @param dto the updated product data
     * @return the updated product response
     * @throws ResourceNotFoundException if the product or any category ID is not found
     */
    public ProductResponseDTO updateProduct(UUID id, ProductDTO dto) {
        log.info("Updating product ID: {}", id);
        try (IUnitOfWork uow = unitOfWorkFactory.create()) {
            uow.begin();
            try {
                IProductRepository productRepo = uow.getProductRepository();
                ICategoryRepository categoryRepo = uow.getCategoryRepository();

                Product existing = productRepo.findById(id)
                        .orElseThrow(() -> new ResourceNotFoundException("Product", "id", id));

                existing.setName(dto.getName());
                existing.setDescription(dto.getDescription());
                existing.setPrice(dto.getPrice());
                existing.setSku(dto.getSku());

                // Update categories atomically within the same transaction
                if (dto.getCategoryIds() != null) {
                    Set<Category> categories = resolveCategoryIds(categoryRepo, dto.getCategoryIds());
                    existing.setCategories(categories);
                }

                Product updated = productRepo.update(existing);
                uow.commit();
                log.info("Product updated successfully: {}", id);
                return mapToResponse(updated);
            } catch (Exception e) {
                uow.rollback();
                log.error("Failed to update product {}: {}", id, e.getMessage());
                throw e;
            }
        }
    }

    /**
     * Deletes a product by its unique identifier.
     *
     * @param id the product UUID
     * @throws ResourceNotFoundException if the product does not exist
     */
    public void deleteProduct(UUID id) {
        log.info("Deleting product ID: {}", id);
        try (IUnitOfWork uow = unitOfWorkFactory.create()) {
            uow.begin();
            try {
                IProductRepository repo = uow.getProductRepository();
                repo.findById(id)
                        .orElseThrow(() -> new ResourceNotFoundException("Product", "id", id));
                repo.deleteById(id);
                uow.commit();
                log.info("Product deleted successfully: {}", id);
            } catch (Exception e) {
                uow.rollback();
                log.error("Failed to delete product {}: {}", id, e.getMessage());
                throw e;
            }
        }
    }

    /**
     * Advanced search with optional keyword, category, and price range filters.
     * Dynamically builds the query based on non-null parameters.
     *
     * @param keyword     search term for name/description (optional)
     * @param categoryIds filter by category UUIDs (optional)
     * @param minPrice    minimum price filter (optional)
     * @param maxPrice    maximum price filter (optional)
     * @param skip        pagination offset
     * @param limit       maximum results
     * @return paginated search results
     */
    public SearchResultDTO<ProductResponseDTO> searchProducts(String keyword, List<UUID> categoryIds,
                                                               BigDecimal minPrice, BigDecimal maxPrice,
                                                               int skip, int limit) {
        validatePagination(skip, limit);
        validatePriceRange(minPrice, maxPrice);
        log.debug("Searching products: keyword={}, categories={}, minPrice={}, maxPrice={}, skip={}, limit={}",
                keyword, categoryIds, minPrice, maxPrice, skip, limit);

        try (IUnitOfWork uow = unitOfWorkFactory.create()) {
            uow.begin();
            try {
                IProductRepository repo = uow.getProductRepository();
                List<Product> products = repo.search(keyword, categoryIds, minPrice, maxPrice, skip, limit);
                long total = repo.searchCount(keyword, categoryIds, minPrice, maxPrice);
                uow.commit();

                List<ProductResponseDTO> items = products.stream()
                        .map(this::mapToResponse)
                        .collect(Collectors.toList());

                return SearchResultDTO.<ProductResponseDTO>builder()
                        .items(items)
                        .total(total)
                        .skip(skip)
                        .limit(limit)
                        .build();
            } catch (Exception e) {
                uow.rollback();
                throw e;
            }
        }
    }

    // ========== Private Helper Methods ==========

    /**
     * Resolves a list of category UUIDs to Category entities.
     * Throws ResourceNotFoundException if any ID is invalid.
     */
    private Set<Category> resolveCategoryIds(ICategoryRepository categoryRepo, List<UUID> categoryIds) {
        Set<Category> categories = new HashSet<>();
        for (UUID categoryId : categoryIds) {
            Category category = categoryRepo.findById(categoryId)
                    .orElseThrow(() -> new ResourceNotFoundException("Category", "id", categoryId));
            categories.add(category);
        }
        return categories;
    }

    /**
     * Validates pagination parameters.
     */
    private void validatePagination(int skip, int limit) {
        if (skip < 0) {
            throw new IllegalArgumentException("Skip value must be non-negative");
        }
        if (limit < 1 || limit > 100) {
            throw new IllegalArgumentException("Limit must be between 1 and 100");
        }
    }

    /**
     * Validates that min price is not greater than max price.
     */
    private void validatePriceRange(BigDecimal minPrice, BigDecimal maxPrice) {
        if (minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0) {
            throw new IllegalArgumentException("min_price cannot be greater than max_price");
        }
    }

    /**
     * Maps a Product entity to its response DTO.
     */
    private ProductResponseDTO mapToResponse(Product product) {
        List<ProductResponseDTO.CategoryResponseDTO> categoryDtos = product.getCategories().stream()
                .map(c -> ProductResponseDTO.CategoryResponseDTO.builder()
                        .id(c.getId())
                        .name(c.getName())
                        .description(c.getDescription())
                        .build())
                .collect(Collectors.toList());

        return ProductResponseDTO.builder()
                .id(product.getId())
                .name(product.getName())
                .description(product.getDescription())
                .price(product.getPrice())
                .sku(product.getSku())
                .categories(categoryDtos)
                .createdAt(product.getCreatedAt())
                .updatedAt(product.getUpdatedAt())
                .build();
    }
}
