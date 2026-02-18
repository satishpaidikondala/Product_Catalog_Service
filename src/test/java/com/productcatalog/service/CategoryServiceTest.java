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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("CategoryService Unit Tests")
class CategoryServiceTest {

    @Mock
    private UnitOfWorkFactory unitOfWorkFactory;
    @Mock
    private IUnitOfWork unitOfWork;
    @Mock
    private ICategoryRepository categoryRepository;

    private CategoryService categoryService;

    @BeforeEach
    void setUp() {
        when(unitOfWorkFactory.create()).thenReturn(unitOfWork);
        when(unitOfWork.getCategoryRepository()).thenReturn(categoryRepository);
        categoryService = new CategoryService(unitOfWorkFactory);
    }

    @Test
    @DisplayName("createCategory - creates and returns category")
    void createCategory_success() {
        CategoryDTO dto = CategoryDTO.builder()
                .name("Electronics")
                .description("Electronic devices")
                .build();

        Category saved = Category.builder()
                .id(UUID.randomUUID())
                .name("Electronics")
                .description("Electronic devices")
                .build();

        when(categoryRepository.findByName("Electronics")).thenReturn(Optional.empty());
        when(categoryRepository.save(any(Category.class))).thenReturn(saved);

        CategoryResponseDTO result = categoryService.createCategory(dto);

        assertThat(result.getName()).isEqualTo("Electronics");
        assertThat(result.getId()).isNotNull();
        verify(unitOfWork).begin();
        verify(unitOfWork).commit();
    }

    @Test
    @DisplayName("createCategory - duplicate name throws DuplicateResourceException")
    void createCategory_duplicate_throwsException() {
        CategoryDTO dto = CategoryDTO.builder()
                .name("Electronics")
                .description("Electronic devices")
                .build();

        Category existing = Category.builder()
                .id(UUID.randomUUID())
                .name("Electronics")
                .build();

        when(categoryRepository.findByName("Electronics")).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> categoryService.createCategory(dto))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("Electronics");

        verify(unitOfWork).rollback();
    }

    @Test
    @DisplayName("getCategoryById - returns category when found")
    void getCategoryById_found() {
        UUID id = UUID.randomUUID();
        Category category = Category.builder()
                .id(id)
                .name("Books")
                .description("Reading materials")
                .build();

        when(categoryRepository.findById(id)).thenReturn(Optional.of(category));

        CategoryResponseDTO result = categoryService.getCategoryById(id);

        assertThat(result.getId()).isEqualTo(id);
        assertThat(result.getName()).isEqualTo("Books");
        verify(unitOfWork).commit();
    }

    @Test
    @DisplayName("getCategoryById - throws ResourceNotFoundException when not found")
    void getCategoryById_notFound_throwsException() {
        UUID id = UUID.randomUUID();
        when(categoryRepository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> categoryService.getCategoryById(id))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(unitOfWork).rollback();
    }

    @Test
    @DisplayName("getAllCategories - returns paginated list")
    void getAllCategories_returnsPaginated() {
        List<Category> categories = List.of(
                Category.builder().id(UUID.randomUUID()).name("Cat1").description("Desc1").build(),
                Category.builder().id(UUID.randomUUID()).name("Cat2").description("Desc2").build()
        );

        when(categoryRepository.findAll(0, 10)).thenReturn(categories);
        when(categoryRepository.count()).thenReturn(2L);

        SearchResultDTO<CategoryResponseDTO> result = categoryService.getAllCategories(0, 10);

        assertThat(result.getItems()).hasSize(2);
        assertThat(result.getTotal()).isEqualTo(2);
        assertThat(result.getSkip()).isEqualTo(0);
        assertThat(result.getLimit()).isEqualTo(10);
    }

    @Test
    @DisplayName("updateCategory - updates name and description")
    void updateCategory_success() {
        UUID id = UUID.randomUUID();
        Category existing = Category.builder()
                .id(id)
                .name("Old Name")
                .description("Old description")
                .build();

        CategoryDTO dto = CategoryDTO.builder()
                .name("New Name")
                .description("New description")
                .build();

        Category updated = Category.builder()
                .id(id)
                .name("New Name")
                .description("New description")
                .build();

        when(categoryRepository.findById(id)).thenReturn(Optional.of(existing));
        when(categoryRepository.findByName("New Name")).thenReturn(Optional.empty());
        when(categoryRepository.update(any(Category.class))).thenReturn(updated);

        CategoryResponseDTO result = categoryService.updateCategory(id, dto);

        assertThat(result.getName()).isEqualTo("New Name");
        verify(unitOfWork).commit();
    }

    @Test
    @DisplayName("deleteCategory - deletes existing category")
    void deleteCategory_success() {
        UUID id = UUID.randomUUID();
        Category category = Category.builder().id(id).name("ToDelete").build();

        when(categoryRepository.findById(id)).thenReturn(Optional.of(category));

        categoryService.deleteCategory(id);

        verify(categoryRepository).deleteById(id);
        verify(unitOfWork).commit();
    }

    @Test
    @DisplayName("deleteCategory - throws ResourceNotFoundException when not found")
    void deleteCategory_notFound_throwsException() {
        UUID id = UUID.randomUUID();
        when(categoryRepository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> categoryService.deleteCategory(id))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(unitOfWork).rollback();
    }
}
