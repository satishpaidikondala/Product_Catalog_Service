package com.productcatalog.service;

import com.productcatalog.dto.ProductDTO;
import com.productcatalog.dto.ProductResponseDTO;
import com.productcatalog.dto.SearchResultDTO;
import com.productcatalog.exception.ResourceNotFoundException;
import com.productcatalog.model.Category;
import com.productcatalog.model.Product;
import com.productcatalog.repository.ICategoryRepository;
import com.productcatalog.repository.IProductRepository;
import com.productcatalog.unitofwork.IUnitOfWork;
import com.productcatalog.unitofwork.UnitOfWorkFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("ProductService Unit Tests")
class ProductServiceTest {

    @Mock
    private UnitOfWorkFactory unitOfWorkFactory;
    @Mock
    private IUnitOfWork unitOfWork;
    @Mock
    private IProductRepository productRepository;
    @Mock
    private ICategoryRepository categoryRepository;

    private ProductService productService;

    @BeforeEach
    void setUp() {
        when(unitOfWorkFactory.create()).thenReturn(unitOfWork);
        when(unitOfWork.getProductRepository()).thenReturn(productRepository);
        when(unitOfWork.getCategoryRepository()).thenReturn(categoryRepository);
        productService = new ProductService(unitOfWorkFactory);
    }

    @Test
    @DisplayName("Should create product without categories")
    void createProduct_noCategoryIds_createsSuccessfully() {
        ProductDTO dto = ProductDTO.builder()
                .name("Test Product")
                .description("A test product")
                .price(new BigDecimal("19.99"))
                .sku("TEST-001")
                .build();

        Product savedProduct = Product.builder()
                .id(UUID.randomUUID())
                .name("Test Product")
                .description("A test product")
                .price(new BigDecimal("19.99"))
                .sku("TEST-001")
                .categories(new HashSet<>())
                .build();

        when(productRepository.save(any(Product.class))).thenReturn(savedProduct);

        ProductResponseDTO result = productService.createProduct(dto);

        assertThat(result.getName()).isEqualTo("Test Product");
        assertThat(result.getSku()).isEqualTo("TEST-001");
        verify(unitOfWork).begin();
        verify(unitOfWork).commit();
    }

    @Test
    @DisplayName("Should create product with categories atomically")
    void createProduct_withCategoryIds_linksCategories() {
        UUID catId = UUID.randomUUID();
        Category category = Category.builder().id(catId).name("Electronics").build();

        ProductDTO dto = ProductDTO.builder()
                .name("Laptop")
                .price(new BigDecimal("999.99"))
                .sku("ELEC-001")
                .categoryIds(List.of(catId))
                .build();

        when(categoryRepository.findById(catId)).thenReturn(Optional.of(category));
        when(productRepository.save(any(Product.class))).thenAnswer(inv -> {
            Product p = inv.getArgument(0);
            p.setId(UUID.randomUUID());
            return p;
        });

        ProductResponseDTO result = productService.createProduct(dto);

        assertThat(result.getName()).isEqualTo("Laptop");
        assertThat(result.getCategories()).hasSize(1);
        verify(unitOfWork).commit();
    }

    @Test
    @DisplayName("Should throw when creating product with non-existing category")
    void createProduct_invalidCategoryId_throwsNotFound() {
        UUID catId = UUID.randomUUID();
        ProductDTO dto = ProductDTO.builder()
                .name("Test")
                .price(new BigDecimal("10.00"))
                .sku("TEST-002")
                .categoryIds(List.of(catId))
                .build();

        when(categoryRepository.findById(catId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.createProduct(dto))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(unitOfWork).rollback();
    }

    @Test
    @DisplayName("Should get product by ID")
    void getProductById_existing_returnsProduct() {
        UUID id = UUID.randomUUID();
        Product product = Product.builder()
                .id(id)
                .name("Found Product")
                .price(new BigDecimal("50.00"))
                .sku("FND-001")
                .categories(new HashSet<>())
                .build();

        when(productRepository.findById(id)).thenReturn(Optional.of(product));

        ProductResponseDTO result = productService.getProductById(id);

        assertThat(result.getName()).isEqualTo("Found Product");
    }

    @Test
    @DisplayName("Should throw 404 when product not found")
    void getProductById_nonExisting_throwsNotFound() {
        UUID id = UUID.randomUUID();
        when(productRepository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.getProductById(id))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("Should return paginated products")
    void getAllProducts_returnsPaginatedResult() {
        List<Product> products = List.of(
                Product.builder().id(UUID.randomUUID()).name("P1").categories(new HashSet<>()).build(),
                Product.builder().id(UUID.randomUUID()).name("P2").categories(new HashSet<>()).build()
        );
        when(productRepository.findAll(0, 10)).thenReturn(products);
        when(productRepository.count()).thenReturn(2L);

        SearchResultDTO<ProductResponseDTO> result = productService.getAllProducts(0, 10);

        assertThat(result.getItems()).hasSize(2);
        assertThat(result.getTotal()).isEqualTo(2L);
    }

    @Test
    @DisplayName("Should delete product")
    void deleteProduct_existing_deletesSuccessfully() {
        UUID id = UUID.randomUUID();
        Product product = Product.builder().id(id).name("ToDelete").build();
        when(productRepository.findById(id)).thenReturn(Optional.of(product));

        productService.deleteProduct(id);

        verify(productRepository).deleteById(id);
        verify(unitOfWork).commit();
    }

    @Test
    @DisplayName("Should search products with filters")
    void searchProducts_withFilters_returnsResults() {
        List<Product> products = List.of(
                Product.builder().id(UUID.randomUUID()).name("Laptop").categories(new HashSet<>()).build()
        );
        when(productRepository.search(eq("laptop"), any(), any(), any(), eq(0), eq(10)))
                .thenReturn(products);
        when(productRepository.searchCount(eq("laptop"), any(), any(), any()))
                .thenReturn(1L);

        SearchResultDTO<ProductResponseDTO> result = productService.searchProducts(
                "laptop", null, null, null, 0, 10);

        assertThat(result.getItems()).hasSize(1);
        assertThat(result.getTotal()).isEqualTo(1L);
    }
}
