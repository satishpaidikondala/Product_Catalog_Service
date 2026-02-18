package com.productcatalog.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.productcatalog.dto.CategoryDTO;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@DisplayName("Category API Integration Tests")
class CategoryControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private static String categoryId;

    @Test
    @Order(1)
    @DisplayName("POST /categories - Create category")
    void createCategory() throws Exception {
        CategoryDTO dto = CategoryDTO.builder()
                .name("Test Category")
                .description("Category for testing")
                .build();

        MvcResult result = mockMvc.perform(post("/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Test Category"))
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andReturn();

        String response = result.getResponse().getContentAsString();
        categoryId = objectMapper.readTree(response).get("id").asText();
    }

    @Test
    @Order(2)
    @DisplayName("GET /categories/{id} - Get category by ID")
    void getCategoryById() throws Exception {
        mockMvc.perform(get("/categories/" + categoryId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Test Category"));
    }

    @Test
    @Order(3)
    @DisplayName("GET /categories - Get all categories")
    void getAllCategories() throws Exception {
        mockMvc.perform(get("/categories")
                        .param("skip", "0")
                        .param("limit", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items").isArray())
                .andExpect(jsonPath("$.total").isNumber());
    }

    @Test
    @Order(4)
    @DisplayName("PUT /categories/{id} - Update category")
    void updateCategory() throws Exception {
        CategoryDTO dto = CategoryDTO.builder()
                .name("Updated Category")
                .description("Updated description")
                .build();

        mockMvc.perform(put("/categories/" + categoryId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Updated Category"));
    }

    @Test
    @Order(5)
    @DisplayName("POST /categories - Invalid input returns 400")
    void createCategory_invalidInput_returns400() throws Exception {
        CategoryDTO dto = CategoryDTO.builder()
                .name("")  // blank name
                .build();

        mockMvc.perform(post("/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    @Order(6)
    @DisplayName("GET /categories/{id} - Non-existent returns 404")
    void getCategoryById_notFound_returns404() throws Exception {
        mockMvc.perform(get("/categories/00000000-0000-0000-0000-000000000000"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    @Order(7)
    @DisplayName("DELETE /categories/{id} - Delete category")
    void deleteCategory() throws Exception {
        mockMvc.perform(delete("/categories/" + categoryId))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/categories/" + categoryId))
                .andExpect(status().isNotFound());
    }
}
