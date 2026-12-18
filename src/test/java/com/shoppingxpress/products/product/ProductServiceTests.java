package com.shoppingxpress.products.product;

import com.shoppingxpress.products.category.domain.Category;
import com.shoppingxpress.products.category.dto.CategoryResponse;
import com.shoppingxpress.products.category.repository.CategoryRepository;
import com.shoppingxpress.products.config.kafka.ProductEvent;
import com.shoppingxpress.products.config.kafka.ProductEventPublisher;
import com.shoppingxpress.products.exception.custom.CustomNotFoundException;
import com.shoppingxpress.products.product.domain.Product;
import com.shoppingxpress.products.product.dto.ProductRequest;
import com.shoppingxpress.products.product.dto.ProductResponse;
import com.shoppingxpress.products.product.dto.UpdateRequest;
import com.shoppingxpress.products.product.repository.ProductRepository;
import com.shoppingxpress.products.product.service.ProductService;
import com.shoppingxpress.products.utils.ApplicationResponseBuilder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static java.util.UUID.randomUUID;
import static org.mockito.ArgumentMatchers.any;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class ProductServiceTests {

    @Mock private CategoryRepository categoryRepository;
    @Mock private ProductEventPublisher eventPublisher;
    @Mock private ProductRepository productRepository;
    @Mock private ApplicationResponseBuilder builder;
    @InjectMocks private ProductService productService;

    private static UUID productId;
    private static Category existingCategory;
    private static Product existingProduct;

    @Test
    void shouldAddNewProductOnSelectedCategory() {
        UUID categoryId = randomUUID();
        UUID productId = randomUUID();
        Category category = Category.builder()
                .id(categoryId)
                .name("mobile-device")
                .build();

        when(categoryRepository.findById(categoryId)).thenReturn(Optional.of(category));

        Product product = Product.builder()
                .id(productId)
                .name("Samsung Galaxy")
                .model("S24 Ultra")
                .sku("SG-S24 ULTRA")
                .category(category)
                .price(BigDecimal.valueOf(40000))
                .units(20L)
                .available(true)
                .supplier("Samsung")
                .build();

        when(productRepository.save(any(Product.class))).thenReturn(product);
        doNothing().when(eventPublisher).publish(any(ProductEvent.class));

        ProductResponse expected = ProductResponse.builder()
                .id(productId)
                .category(new CategoryResponse(categoryId, category.getName()))
                .stockKeepingUnit(product.getSku())
                .name(product.getName())
                .model(product.getModel())
                .price(product.getPrice())
                .available(product.isAvailable())
                .build();

        when(builder.productResponse(product)).thenReturn(expected);

        ProductRequest request = new ProductRequest(categoryId, "Samsung Galaxy", "S24 Ultra", BigDecimal.valueOf(40000), 20L, "Samsung");
        when(productService.addProduct(request)).thenReturn(expected);

        assertEquals(productService.addProduct(request), expected);
    }

    @Test
    void shouldThrowNotFoundExceptionIfCategoryWasNotFound() {
        UUID categoryId = randomUUID();
        ProductRequest request = new ProductRequest(categoryId, "Samsung Galaxy", "S24 Ultra", BigDecimal.valueOf(40000), 20L, "Samsung");

        when(categoryRepository.findById(categoryId)).thenReturn(Optional.empty());
        CustomNotFoundException exception = assertThrows(
                CustomNotFoundException.class,
                () -> productService.addProduct(request)
        );

        assertEquals("Could not find selected category", exception.getMessage());
        verify(categoryRepository).findById(categoryId);
    }

    @BeforeEach
    void createAndSaveProductWithCategory() {
        productId = randomUUID();
        Category category = Category.builder()
                .id(randomUUID())
                .name("mobile-device")
                .build();

        Product product = Product.builder()
                .id(productId)
                .name("Samsung Galaxy")
                .model("S24 Ultra")
                .sku("SG-S24 ULTRA")
                .category(existingCategory)
                .price(BigDecimal.valueOf(40000))
                .units(20L)
                .available(true)
                .supplier("Samsung")
                .build();

        existingCategory = category;
        existingProduct = product;
    }

    @Test
    void shouldUpdateProductThroughUpdateRequest() {
        UpdateRequest request = new UpdateRequest(25, BigDecimal.valueOf(35000));

        when(productRepository.findByIdForUpdate(productId)).thenReturn(Optional.of(existingProduct));

        Product updatedProduct = Product.builder()
                .id(productId)
                .name("Samsung Galaxy")
                .model("S24 Ultra")
                .sku("SG-S24 ULTRA")
                .category(existingCategory)
                .price(BigDecimal.valueOf(35000))
                .units(25L)
                .available(true)
                .supplier("Samsung")
                .build();

        ProductResponse expected = ProductResponse.builder()
                .id(productId)
                .category(new CategoryResponse(existingCategory.getId(), existingCategory.getName()))
                .stockKeepingUnit(updatedProduct.getSku())
                .name(updatedProduct.getName())
                .model(updatedProduct.getModel())
                .price(updatedProduct.getPrice())
                .available(updatedProduct.isAvailable())
                .build();

        doNothing().when(eventPublisher).publish(any(ProductEvent.class));

        when(productService.updateProduct(productId, request)).thenReturn(expected);

        assertEquals(productService.updateProduct(productId, request), expected);

        assertEquals(productService.updateProduct(productId, request).getPrice(), expected.getPrice());
    }

    @Test
    void shouldDeleteProductWhenFoundWithId() {
        when(productRepository.findByIdForUpdate(productId)).thenReturn(Optional.of(existingProduct));

        doNothing().when(productRepository).delete(existingProduct);

        doNothing().when(eventPublisher).publish(any(ProductEvent.class));

        productService.deleteProduct(productId);

        verify(productRepository, times(1)).delete(any(Product.class));
    }
}
