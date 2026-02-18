package com.productcatalog.repository;

import com.productcatalog.model.Product;
import com.productcatalog.repository.impl.ProductRepositoryImpl;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("ProductRepository Unit Tests")
class ProductRepositoryTest {

    @Mock
    private EntityManager entityManager;

    @Mock
    private TypedQuery<Product> typedQuery;

    @Mock
    private TypedQuery<Long> countQuery;

    private ProductRepositoryImpl productRepository;

    @BeforeEach
    void setUp() {
        productRepository = new ProductRepositoryImpl(entityManager);
    }

    @Test
    @DisplayName("Should find product by ID")
    void findById_existingProduct_returnsProduct() {
        UUID id = UUID.randomUUID();
        Product product = Product.builder().id(id).name("Test Product").build();
        when(entityManager.find(Product.class, id)).thenReturn(product);

        Optional<Product> result = productRepository.findById(id);

        assertThat(result).isPresent();
        assertThat(result.get().getName()).isEqualTo("Test Product");
        verify(entityManager).find(Product.class, id);
    }

    @Test
    @DisplayName("Should return empty when product not found")
    void findById_nonExistingProduct_returnsEmpty() {
        UUID id = UUID.randomUUID();
        when(entityManager.find(Product.class, id)).thenReturn(null);

        Optional<Product> result = productRepository.findById(id);

        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("Should return paginated list of products")
    void findAll_withPagination_returnsProducts() {
        List<Product> products = List.of(
                Product.builder().name("Product 1").build(),
                Product.builder().name("Product 2").build()
        );
        when(entityManager.createQuery(anyString(), eq(Product.class))).thenReturn(typedQuery);
        when(typedQuery.setFirstResult(0)).thenReturn(typedQuery);
        when(typedQuery.setMaxResults(10)).thenReturn(typedQuery);
        when(typedQuery.getResultList()).thenReturn(products);

        List<Product> result = productRepository.findAll(0, 10);

        assertThat(result).hasSize(2);
        verify(typedQuery).setFirstResult(0);
        verify(typedQuery).setMaxResults(10);
    }

    @Test
    @DisplayName("Should return product count")
    void count_returnsTotal() {
        when(entityManager.createQuery(anyString(), eq(Long.class))).thenReturn(countQuery);
        when(countQuery.getSingleResult()).thenReturn(5L);

        long result = productRepository.count();

        assertThat(result).isEqualTo(5L);
    }

    @Test
    @DisplayName("Should persist new product")
    void save_newProduct_callsPersist() {
        Product product = Product.builder()
                .name("New Product")
                .price(new BigDecimal("29.99"))
                .sku("TEST-001")
                .build();

        Product result = productRepository.save(product);

        assertThat(result).isEqualTo(product);
        verify(entityManager).persist(product);
    }

    @Test
    @DisplayName("Should merge updated product")
    void update_existingProduct_callsMerge() {
        Product product = Product.builder()
                .id(UUID.randomUUID())
                .name("Updated Product")
                .build();
        when(entityManager.merge(product)).thenReturn(product);

        Product result = productRepository.update(product);

        assertThat(result).isEqualTo(product);
        verify(entityManager).merge(product);
    }

    @Test
    @DisplayName("Should delete existing product by ID")
    void deleteById_existingProduct_removesProduct() {
        UUID id = UUID.randomUUID();
        Product product = Product.builder().id(id).name("To Delete").build();
        when(entityManager.find(Product.class, id)).thenReturn(product);

        productRepository.deleteById(id);

        verify(entityManager).remove(product);
    }

    @Test
    @DisplayName("Should not throw when deleting non-existing product")
    void deleteById_nonExistingProduct_doesNothing() {
        UUID id = UUID.randomUUID();
        when(entityManager.find(Product.class, id)).thenReturn(null);

        productRepository.deleteById(id);

        verify(entityManager, never()).remove(any());
    }
}
