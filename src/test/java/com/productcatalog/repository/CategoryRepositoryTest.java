package com.productcatalog.repository;

import com.productcatalog.model.Category;
import com.productcatalog.repository.impl.CategoryRepositoryImpl;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("CategoryRepository Unit Tests")
class CategoryRepositoryTest {

    @Mock
    private EntityManager entityManager;

    @Mock
    private TypedQuery<Category> typedQuery;

    @Mock
    private TypedQuery<Long> countQuery;

    private CategoryRepositoryImpl categoryRepository;

    @BeforeEach
    void setUp() {
        categoryRepository = new CategoryRepositoryImpl(entityManager);
    }

    @Test
    @DisplayName("Should find category by ID")
    void findById_existing_returnsCategory() {
        UUID id = UUID.randomUUID();
        Category category = Category.builder().id(id).name("Electronics").build();
        when(entityManager.find(Category.class, id)).thenReturn(category);

        Optional<Category> result = categoryRepository.findById(id);

        assertThat(result).isPresent();
        assertThat(result.get().getName()).isEqualTo("Electronics");
    }

    @Test
    @DisplayName("Should return empty when category not found")
    void findById_nonExisting_returnsEmpty() {
        UUID id = UUID.randomUUID();
        when(entityManager.find(Category.class, id)).thenReturn(null);

        Optional<Category> result = categoryRepository.findById(id);

        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("Should find category by name")
    void findByName_existing_returnsCategory() {
        Category category = Category.builder().name("Electronics").build();
        when(entityManager.createQuery(anyString(), eq(Category.class))).thenReturn(typedQuery);
        when(typedQuery.setParameter("name", "Electronics")).thenReturn(typedQuery);
        when(typedQuery.getResultList()).thenReturn(List.of(category));

        Optional<Category> result = categoryRepository.findByName("Electronics");

        assertThat(result).isPresent();
        assertThat(result.get().getName()).isEqualTo("Electronics");
    }

    @Test
    @DisplayName("Should return empty when category name not found")
    void findByName_nonExisting_returnsEmpty() {
        when(entityManager.createQuery(anyString(), eq(Category.class))).thenReturn(typedQuery);
        when(typedQuery.setParameter("name", "Unknown")).thenReturn(typedQuery);
        when(typedQuery.getResultList()).thenReturn(Collections.emptyList());

        Optional<Category> result = categoryRepository.findByName("Unknown");

        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("Should persist new category")
    void save_newCategory_callsPersist() {
        Category category = Category.builder().name("Books").build();

        Category result = categoryRepository.save(category);

        assertThat(result).isEqualTo(category);
        verify(entityManager).persist(category);
    }

    @Test
    @DisplayName("Should merge updated category")
    void update_existingCategory_callsMerge() {
        Category category = Category.builder().id(UUID.randomUUID()).name("Updated").build();
        when(entityManager.merge(category)).thenReturn(category);

        Category result = categoryRepository.update(category);

        assertThat(result).isEqualTo(category);
        verify(entityManager).merge(category);
    }

    @Test
    @DisplayName("Should delete category by ID")
    void deleteById_existing_removesCategory() {
        UUID id = UUID.randomUUID();
        Category category = Category.builder().id(id).name("ToDelete").build();
        when(entityManager.find(Category.class, id)).thenReturn(category);

        categoryRepository.deleteById(id);

        verify(entityManager).remove(category);
    }

    @Test
    @DisplayName("Should return category count")
    void count_returnsTotal() {
        when(entityManager.createQuery(anyString(), eq(Long.class))).thenReturn(countQuery);
        when(countQuery.getSingleResult()).thenReturn(3L);

        long result = categoryRepository.count();

        assertThat(result).isEqualTo(3L);
    }
}
