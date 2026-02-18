package com.productcatalog.service;

import com.productcatalog.dto.CategoryDTO;
import com.productcatalog.dto.CategoryResponseDTO;
import com.productcatalog.dto.SearchResultDTO;
import com.productcatalog.exception.DuplicateResourceException;
import com.productcatalog.exception.ResourceNotFoundException;
import com.productcatalog.model.Category;
import com.productcatalog.repository.ICategoryRepository;
import com.productcatalog.unitofwork.IUnitOfWork;
import com.productcatalog.unitofwork.UnitOfWorkFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Service layer for Category business logic.
 * All data access is mediated through the Unit of Work pattern,
 * ensuring transactional integrity across repository operations.
 */
@Service
public class CategoryService {

    private static final Logger log = LoggerFactory.getLogger(CategoryService.class);

    private final UnitOfWorkFactory unitOfWorkFactory;

    public CategoryService(UnitOfWorkFactory unitOfWorkFactory) {
        this.unitOfWorkFactory = unitOfWorkFactory;
    }

    /**
     * Creates a new category with a unique name.
     *
     * @param dto the category data transfer object
     * @return the created category response
     * @throws DuplicateResourceException if a category with the same name already exists
     */
    public CategoryResponseDTO createCategory(CategoryDTO dto) {
        log.info("Creating category: {}", dto.getName());
        try (IUnitOfWork uow = unitOfWorkFactory.create()) {
            uow.begin();
            try {
                ICategoryRepository repo = uow.getCategoryRepository();

                // Enforce unique name constraint at service layer
                repo.findByName(dto.getName()).ifPresent(existing -> {
                    throw new DuplicateResourceException("Category with name '" + dto.getName() + "' already exists");
                });

                Category category = Category.builder()
                        .name(dto.getName())
                        .description(dto.getDescription())
                        .build();

                Category saved = repo.save(category);
                uow.commit();
                log.info("Category created successfully with ID: {}", saved.getId());
                return mapToResponse(saved);
            } catch (Exception e) {
                uow.rollback();
                log.error("Failed to create category '{}': {}", dto.getName(), e.getMessage());
                throw e;
            }
        }
    }

    /**
     * Retrieves a category by its unique identifier.
     *
     * @param id the category UUID
     * @return the category response
     * @throws ResourceNotFoundException if the category does not exist
     */
    public CategoryResponseDTO getCategoryById(UUID id) {
        log.debug("Fetching category by ID: {}", id);
        try (IUnitOfWork uow = unitOfWorkFactory.create()) {
            uow.begin();
            try {
                Category category = uow.getCategoryRepository().findById(id)
                        .orElseThrow(() -> new ResourceNotFoundException("Category", "id", id));
                uow.commit();
                return mapToResponse(category);
            } catch (Exception e) {
                uow.rollback();
                throw e;
            }
        }
    }

    /**
     * Retrieves a paginated list of all categories.
     *
     * @param skip number of items to skip
     * @param limit maximum number of items to return
     * @return paginated result containing categories and total count
     */
    public SearchResultDTO<CategoryResponseDTO> getAllCategories(int skip, int limit) {
        validatePagination(skip, limit);
        log.debug("Fetching all categories with skip={}, limit={}", skip, limit);
        try (IUnitOfWork uow = unitOfWorkFactory.create()) {
            uow.begin();
            try {
                ICategoryRepository repo = uow.getCategoryRepository();
                List<Category> categories = repo.findAll(skip, limit);
                long total = repo.count();
                uow.commit();

                List<CategoryResponseDTO> items = categories.stream()
                        .map(this::mapToResponse)
                        .collect(Collectors.toList());

                return SearchResultDTO.<CategoryResponseDTO>builder()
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
     * Updates an existing category's name and description.
     *
     * @param id  the category UUID
     * @param dto the updated category data
     * @return the updated category response
     * @throws ResourceNotFoundException if the category does not exist
     * @throws DuplicateResourceException if the new name conflicts with another category
     */
    public CategoryResponseDTO updateCategory(UUID id, CategoryDTO dto) {
        log.info("Updating category ID: {}", id);
        try (IUnitOfWork uow = unitOfWorkFactory.create()) {
            uow.begin();
            try {
                ICategoryRepository repo = uow.getCategoryRepository();

                Category existing = repo.findById(id)
                        .orElseThrow(() -> new ResourceNotFoundException("Category", "id", id));

                // Check for duplicate name only if changing
                if (!existing.getName().equals(dto.getName())) {
                    repo.findByName(dto.getName()).ifPresent(dup -> {
                        throw new DuplicateResourceException("Category with name '" + dto.getName() + "' already exists");
                    });
                }

                existing.setName(dto.getName());
                existing.setDescription(dto.getDescription());

                Category updated = repo.update(existing);
                uow.commit();
                log.info("Category updated successfully: {}", id);
                return mapToResponse(updated);
            } catch (Exception e) {
                uow.rollback();
                log.error("Failed to update category {}: {}", id, e.getMessage());
                throw e;
            }
        }
    }

    /**
     * Deletes a category by its unique identifier.
     *
     * @param id the category UUID
     * @throws ResourceNotFoundException if the category does not exist
     */
    public void deleteCategory(UUID id) {
        log.info("Deleting category ID: {}", id);
        try (IUnitOfWork uow = unitOfWorkFactory.create()) {
            uow.begin();
            try {
                ICategoryRepository repo = uow.getCategoryRepository();
                repo.findById(id)
                        .orElseThrow(() -> new ResourceNotFoundException("Category", "id", id));
                repo.deleteById(id);
                uow.commit();
                log.info("Category deleted successfully: {}", id);
            } catch (Exception e) {
                uow.rollback();
                log.error("Failed to delete category {}: {}", id, e.getMessage());
                throw e;
            }
        }
    }

    // ========== Private Helper Methods ==========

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
     * Maps a Category entity to its response DTO.
     */
    private CategoryResponseDTO mapToResponse(Category category) {
        return CategoryResponseDTO.builder()
                .id(category.getId())
                .name(category.getName())
                .description(category.getDescription())
                .build();
    }
}
