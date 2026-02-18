package com.productcatalog.controller;

import com.productcatalog.dto.*;
import com.productcatalog.service.ProductService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/products")
@Tag(name = "Products", description = "Product management endpoints")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @PostMapping
    @Operation(summary = "Create a new product", description = "Creates a product and optionally assigns it to categories")
    @ApiResponse(responseCode = "201", description = "Product created successfully")
    @ApiResponse(responseCode = "400", description = "Invalid input")
    public ResponseEntity<ProductResponseDTO> createProduct(@Valid @RequestBody ProductDTO dto) {
        ProductResponseDTO created = productService.createProduct(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get product by ID")
    @ApiResponse(responseCode = "200", description = "Product found")
    @ApiResponse(responseCode = "404", description = "Product not found")
    public ResponseEntity<ProductResponseDTO> getProductById(@PathVariable UUID id) {
        return ResponseEntity.ok(productService.getProductById(id));
    }

    @GetMapping
    @Operation(summary = "Get all products", description = "Returns a paginated list of all products")
    @ApiResponse(responseCode = "200", description = "Products retrieved successfully")
    public ResponseEntity<SearchResultDTO<ProductResponseDTO>> getAllProducts(
            @Parameter(description = "Number of items to skip") @RequestParam(defaultValue = "0") int skip,
            @Parameter(description = "Maximum items to return") @RequestParam(defaultValue = "10") int limit) {
        return ResponseEntity.ok(productService.getAllProducts(skip, limit));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a product", description = "Updates product details and category assignments")
    @ApiResponse(responseCode = "200", description = "Product updated successfully")
    @ApiResponse(responseCode = "404", description = "Product not found")
    public ResponseEntity<ProductResponseDTO> updateProduct(
            @PathVariable UUID id,
            @Valid @RequestBody ProductDTO dto) {
        return ResponseEntity.ok(productService.updateProduct(id, dto));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a product")
    @ApiResponse(responseCode = "204", description = "Product deleted successfully")
    @ApiResponse(responseCode = "404", description = "Product not found")
    public ResponseEntity<Void> deleteProduct(@PathVariable UUID id) {
        productService.deleteProduct(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/search")
    @Operation(summary = "Search products", description = "Advanced search with keyword, category, and price range filters")
    @ApiResponse(responseCode = "200", description = "Search results returned")
    public ResponseEntity<SearchResultDTO<ProductResponseDTO>> searchProducts(
            @Parameter(description = "Search keyword (name/description)") @RequestParam(required = false) String q,
            @Parameter(description = "Filter by category IDs") @RequestParam(name = "category_id", required = false) List<UUID> categoryId,
            @Parameter(description = "Minimum price") @RequestParam(name = "min_price", required = false) BigDecimal minPrice,
            @Parameter(description = "Maximum price") @RequestParam(name = "max_price", required = false) BigDecimal maxPrice,
            @Parameter(description = "Number of items to skip") @RequestParam(defaultValue = "0") int skip,
            @Parameter(description = "Maximum items to return") @RequestParam(defaultValue = "10") int limit) {
        return ResponseEntity.ok(productService.searchProducts(q, categoryId, minPrice, maxPrice, skip, limit));
    }
}
