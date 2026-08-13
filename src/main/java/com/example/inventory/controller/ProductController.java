package com.example.inventory.controller;

import com.example.inventory.dto.ProductRequest;
import com.example.inventory.dto.StockRequest;
import com.example.inventory.model.Product;
import com.example.inventory.model.StockTransaction;
import com.example.inventory.service.ProductService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/products")
@Tag(name = "Products", description = "Product and stock management endpoints")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping
    @Operation(summary = "List products with optional filters (name, categoryId, lowStock)")
    public List<Product> list(@RequestParam(required = false) String name,
                              @RequestParam(required = false) Long categoryId,
                              @RequestParam(required = false) Boolean lowStock) {
        return productService.findAll(name, categoryId, lowStock);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a product by id")
    public Product get(@PathVariable Long id) {
        return productService.findById(id);
    }

    @PostMapping
    @Operation(summary = "Create a new product")
    public ResponseEntity<Product> create(@Valid @RequestBody ProductRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(productService.create(request));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update an existing product")
    public Product update(@PathVariable Long id, @Valid @RequestBody ProductRequest request) {
        return productService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a product")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        productService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/stock-in")
    @Operation(summary = "Add stock to a product")
    public Product stockIn(@PathVariable Long id, @Valid @RequestBody StockRequest request) {
        return productService.stockIn(id, request);
    }

    @PostMapping("/{id}/stock-out")
    @Operation(summary = "Remove stock from a product")
    public Product stockOut(@PathVariable Long id, @Valid @RequestBody StockRequest request) {
        return productService.stockOut(id, request);
    }

    @PostMapping("/{id}/adjust")
    @Operation(summary = "Set the exact stock quantity of a product (adjustment)")
    public Product adjust(@PathVariable Long id, @Valid @RequestBody StockRequest request) {
        return productService.adjust(id, request);
    }

    @GetMapping("/{id}/transactions")
    @Operation(summary = "Get the stock transaction history of a product")
    public List<StockTransaction> transactions(@PathVariable Long id) {
        return productService.transactions(id);
    }
}