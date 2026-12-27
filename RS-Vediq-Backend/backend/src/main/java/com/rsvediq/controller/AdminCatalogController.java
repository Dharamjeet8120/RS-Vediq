package com.rsvediq.controller;

import com.rsvediq.dto.Dtos.BulkActiveRequest;
import com.rsvediq.dto.Dtos.CategoryRequest;
import com.rsvediq.dto.Dtos.ProductRequest;
import com.rsvediq.dto.Dtos.ReorderRequest;
import com.rsvediq.dto.Views.CategoryView;
import com.rsvediq.dto.Views.ProductView;
import com.rsvediq.service.CategoryService;
import com.rsvediq.service.ProductService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Products and product filters. */
@RestController
@RequestMapping("/api/admin")
public class AdminCatalogController {

    private final ProductService products;
    private final CategoryService categories;

    public AdminCatalogController(ProductService products, CategoryService categories) {
        this.products = products;
        this.categories = categories;
    }

    // ---- categories (filters) ----

    @GetMapping("/categories")
    public List<CategoryView> categories() {
        return categories.list();
    }

    @PostMapping("/categories")
    @ResponseStatus(HttpStatus.CREATED)
    public CategoryView createCategory(@Valid @RequestBody CategoryRequest req) {
        return categories.create(req);
    }

    @PutMapping("/categories/{id}")
    public CategoryView updateCategory(@PathVariable Long id, @Valid @RequestBody CategoryRequest req) {
        return categories.update(id, req);
    }

    @DeleteMapping("/categories/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCategory(@PathVariable Long id) {
        categories.delete(id);
    }

    @PutMapping("/categories/order")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void reorderCategories(@Valid @RequestBody ReorderRequest req) {
        categories.reorder(req.ids());
    }

    // ---- products ----

    @GetMapping("/products")
    public List<ProductView> products() {
        return products.list();
    }

    @GetMapping("/products/{id}")
    public ProductView product(@PathVariable Long id) {
        return products.get(id);
    }

    @PostMapping("/products")
    @ResponseStatus(HttpStatus.CREATED)
    public ProductView createProduct(@Valid @RequestBody ProductRequest req) {
        return products.create(req);
    }

    @PutMapping("/products/{id}")
    public ProductView updateProduct(@PathVariable Long id, @Valid @RequestBody ProductRequest req) {
        return products.update(id, req);
    }

    @PostMapping("/products/{id}/duplicate")
    @ResponseStatus(HttpStatus.CREATED)
    public ProductView duplicate(@PathVariable Long id) {
        return products.duplicate(id);
    }

    @DeleteMapping("/products/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteProduct(@PathVariable Long id) {
        products.delete(id);
    }

    @PutMapping("/products/order")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void reorderProducts(@Valid @RequestBody ReorderRequest req) {
        products.reorder(req.ids());
    }

    @PutMapping("/products/active")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void productsActive(@Valid @RequestBody BulkActiveRequest req) {
        products.setActive(req.ids(), req.active());
    }
}
