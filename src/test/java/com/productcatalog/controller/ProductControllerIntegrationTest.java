package com.productcatalog.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.productcatalog.dto.CategoryDTO;
import com.productcatalog.dto.ProductDTO;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@DisplayName("Product API Integration Tests")
class ProductControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private static String categoryId;
    private static String productId;

    @Test
    @Order(1)
    @DisplayName("POST /categories - Create category")
    void createCategory() throws Exception {
        CategoryDTO dto = CategoryDTO.builder()
                .name("Integration Test Category")
                .description("Category for integration testing")
                .build();

        MvcResult result = mockMvc.perform(post("/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Integration Test Category"))
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andReturn();

        String response = result.getResponse().getContentAsString();
        categoryId = objectMapper.readTree(response).get("id").asText();
    }

    @Test
    @Order(2)
    @DisplayName("POST /products - Create product with category")
    void createProduct() throws Exception {
        ProductDTO dto = ProductDTO.builder()
                .name("Integration Test Product")
                .description("Product for integration testing")
                .price(new BigDecimal("49.99"))
                .sku("INT-TEST-001")
                .categoryIds(List.of(java.util.UUID.fromString(categoryId)))
                .build();

        MvcResult result = mockMvc.perform(post("/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Integration Test Product"))
                .andExpect(jsonPath("$.sku").value("INT-TEST-001"))
                .andExpect(jsonPath("$.price").value(49.99))
                .andExpect(jsonPath("$.categories", hasSize(1)))
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andReturn();

        String response = result.getResponse().getContentAsString();
        productId = objectMapper.readTree(response).get("id").asText();
    }

    @Test
    @Order(3)
    @DisplayName("GET /products/{id} - Get product by ID")
    void getProductById() throws Exception {
        mockMvc.perform(get("/products/" + productId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Integration Test Product"))
                .andExpect(jsonPath("$.categories", hasSize(1)));
    }

    @Test
    @Order(4)
    @DisplayName("GET /products - Get all products with pagination")
    void getAllProducts() throws Exception {
        mockMvc.perform(get("/products")
                        .param("skip", "0")
                        .param("limit", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items").isArray())
                .andExpect(jsonPath("$.total").isNumber())
                .andExpect(jsonPath("$.skip").value(0))
                .andExpect(jsonPath("$.limit").value(10));
    }

    @Test
    @Order(5)
    @DisplayName("PUT /products/{id} - Update product")
    void updateProduct() throws Exception {
        ProductDTO dto = ProductDTO.builder()
                .name("Updated Integration Product")
                .description("Updated description")
                .price(new BigDecimal("59.99"))
                .sku("INT-TEST-001")
                .categoryIds(List.of(java.util.UUID.fromString(categoryId)))
                .build();

        mockMvc.perform(put("/products/" + productId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Updated Integration Product"))
                .andExpect(jsonPath("$.price").value(59.99));
    }

    @Test
    @Order(6)
    @DisplayName("GET /products/search - Search by keyword")
    void searchByKeyword() throws Exception {
        mockMvc.perform(get("/products/search")
                        .param("q", "Updated"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items").isArray())
                .andExpect(jsonPath("$.total").isNumber());
    }

    @Test
    @Order(7)
    @DisplayName("GET /products/search - Search by price range")
    void searchByPriceRange() throws Exception {
        mockMvc.perform(get("/products/search")
                        .param("min_price", "50")
                        .param("max_price", "100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items").isArray());
    }

    @Test
    @Order(8)
    @DisplayName("GET /products/search - Search by category")
    void searchByCategory() throws Exception {
        mockMvc.perform(get("/products/search")
                        .param("category_id", categoryId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items").isArray());
    }

    @Test
    @Order(9)
    @DisplayName("POST /products - Invalid input returns 400")
    void createProduct_invalidInput_returns400() throws Exception {
        ProductDTO dto = ProductDTO.builder()
                .name("")   // blank name
                .price(new BigDecimal("-5"))  // negative price
                .sku("")  // blank sku
                .build();

        mockMvc.perform(post("/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    @Order(10)
    @DisplayName("GET /products/{id} - Non-existent returns 404")
    void getProductById_notFound_returns404() throws Exception {
        mockMvc.perform(get("/products/00000000-0000-0000-0000-000000000000"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    @Order(11)
    @DisplayName("DELETE /products/{id} - Delete product")
    void deleteProduct() throws Exception {
        mockMvc.perform(delete("/products/" + productId))
                .andExpect(status().isNoContent());

        // Verify deletion
        mockMvc.perform(get("/products/" + productId))
                .andExpect(status().isNotFound());
    }

    @Test
    @Order(12)
    @DisplayName("GET /health - Health check")
    void healthCheck() throws Exception {
        mockMvc.perform(get("/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }
}
