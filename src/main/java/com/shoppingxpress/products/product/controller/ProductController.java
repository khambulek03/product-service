package com.shoppingxpress.products.product.controller;

import com.shoppingxpress.products.product.dto.ProductRequest;
import com.shoppingxpress.products.product.dto.ProductResponse;
import com.shoppingxpress.products.product.dto.UpdateRequest;
import com.shoppingxpress.products.product.service.ProductService;
import com.shoppingxpress.products.utils.PageResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

import static java.lang.String.format;
import static org.springframework.http.HttpStatus.CREATED;

@RestController
@RequiredArgsConstructor
@RequestMapping("/products")
public class ProductController {

    private final ProductService productService;

    @PostMapping
    public ResponseEntity<ProductResponse> add(@Valid @RequestBody ProductRequest request) {
        ProductResponse response = productService.addProduct(request);
        return ResponseEntity.status(CREATED).body(response);
    }

    @GetMapping
    public ResponseEntity<PageResponse<ProductResponse>> getProducts(
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size,
            @RequestParam(name = "key", required = false) String key,
            @RequestParam(name = "sort", defaultValue = "name") String sort,
            @RequestParam(name = "dir", defaultValue = "ASC") String dir
    ) {
        PageResponse<ProductResponse> response = productService.getProducts(page, size, key, sort, dir);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{categoryId}")
    public ResponseEntity<PageResponse<ProductResponse>> getProductsByCategory(
            @PathVariable(name = "categoryId") UUID categoryId,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size,
            @RequestParam(name = "key", required = false) String key,
            @RequestParam(name = "sort", defaultValue = "name") String sort,
            @RequestParam(name = "dir", defaultValue = "ASC") String dir
    ) {
        PageResponse<ProductResponse> response = productService.getProductsByCategory(categoryId, page, size, key, sort, dir);
        return ResponseEntity.ok(response);
    }

    @PutMapping("/{productId}")
    public ResponseEntity<ProductResponse> updateProduct(@PathVariable(name = "productId") UUID productId, @Valid @RequestBody UpdateRequest request) {
        ProductResponse response = productService.updateProduct(productId, request);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{productId}")
    public ResponseEntity<String> deleteProduct(@PathVariable(name = "productId") UUID productId) {
        productService.deleteProduct(productId);
        return ResponseEntity.ok(format("Product %s was deleted", productId));
    }
}
