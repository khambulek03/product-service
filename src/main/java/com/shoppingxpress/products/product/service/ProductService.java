package com.shoppingxpress.products.product.service;

import com.shoppingxpress.products.category.domain.Category;
import com.shoppingxpress.products.category.repository.CategoryRepository;
import com.shoppingxpress.products.config.kafka.ProductEvent;
import com.shoppingxpress.products.config.kafka.ProductEventPublisher;
import com.shoppingxpress.products.exception.custom.CustomNotFoundException;
import com.shoppingxpress.products.product.domain.Product;
import com.shoppingxpress.products.product.dto.ProductRequest;
import com.shoppingxpress.products.product.dto.ProductResponse;
import com.shoppingxpress.products.product.dto.UpdateRequest;
import com.shoppingxpress.products.product.repository.ProductRepository;
import com.shoppingxpress.products.product.specifications.ProductSpecification;
import com.shoppingxpress.products.utils.ApplicationResponseBuilder;
import com.shoppingxpress.products.utils.PageResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.UUID;

import static com.shoppingxpress.products.config.kafka.EventType.PRODUCT_CREATED;
import static java.lang.String.format;
import static java.util.UUID.randomUUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProductService {

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;
    private final ApplicationResponseBuilder builder;

    private final ProductEventPublisher eventPublisher;

    private PageResponse<ProductResponse> buildPage(Page<ProductResponse> products) {
        return new PageResponse<>(
                new ArrayList<>(products.getContent()),
                products.getNumber(),
                products.getSize(),
                products.getTotalElements(),
                products.getTotalPages()
        );
    }

    private String sku(String name, String model) {
        if (name.isBlank() || model.isBlank()) {
            IllegalArgumentException exception = new IllegalArgumentException("Parameter name and model for product cannot be null/blank");
            log.error("An exception has occurred: {}", exception.getMessage());
            throw new IllegalArgumentException("Parameter name and model for product cannot be null/blank");
        }

        return format("P(%s)-M(%s)", name, model);
    }

    @Caching(
            evict = {
                    @CacheEvict(value = "all-products", allEntries = true),
                    @CacheEvict(value = "products-by-model", allEntries = true),
                    @CacheEvict(value = "all-products-in-category", allEntries = true)
            }
    )
    public ProductResponse addProduct(ProductRequest request) {
        Category category = categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> new CustomNotFoundException("Could not find selected category"));

        Product product = Product.builder()
                .name(request.getName())
                .model(request.getModel())
                .sku(sku(request.getName(), request.getModel()))
                .category(category)
                .price(request.getPrice())
                .units(request.getUnits())
                .available(true)
                .supplier(request.getSupplier())
                .build();

        Product addedProduct = productRepository.save(product);

        eventPublisher.publish(new ProductEvent(
                randomUUID().toString(),
                PRODUCT_CREATED,
                addedProduct.getId(),
                addedProduct.getName(),
                addedProduct.getSku(),
                addedProduct.getCategory().getName(),
                addedProduct.getPrice(),
                addedProduct.getUnits(),
                addedProduct.getSupplier())
        );

        return builder.productResponse(addedProduct);
    }

    private static Sort.Direction direction(String dir) {
        if (dir == null || dir.isBlank()) {
            return Sort.Direction.ASC;
        }
        else {
            if (dir.equalsIgnoreCase("asc") || dir.equalsIgnoreCase("ascending")) {
                return Sort.Direction.ASC;
            }
            return Sort.Direction.DESC;
        }
    }

    private static Pageable pageable(int page, int size, String sort, String dir) {
        Sort.Direction direction = direction(dir);
        if (sort == null || sort.isBlank()) {
            return PageRequest.of(page, size);
        }
        else {
            return PageRequest.of(page, size, Sort.by(direction, sort));
        }
    }

    @Cacheable(
            value = "all-products",
            key = "#page + ':' + #size + ':' +  (#key != null ? #key : '') + ':' + (#sort != null ? #sort.trim() : '')" +
                    " + ':' + (#dir != null ? #dir.trim() : '')",
            unless = "#result == null || #result.content.isEmpty()"
    )
    public PageResponse<ProductResponse> getProducts(int page, int size, String key, String sort, String dir) {
        log.info("\"all-products\" - Cache is empty and mysql database is hit");
        Pageable pageable = pageable(page, size, sort, dir);
        Specification<Product> specification = Specification.allOf(ProductSpecification.byKey(key));
        Page<ProductResponse> products = productRepository.findAll(specification, pageable)
                .map(builder::productResponse);
        return buildPage(products);
    }

    @Cacheable(
            value = "all-products-in-category",
            key = "#categoryId + ':' + #page + ':' + #size + ':' +  " +
                    "(#key != null ? #key.trim().toLowerCase() : '') + ':' + (#sort != null ? #sort.trim() : '')" +
                    " + ':' + (#dir != null ? #dir.trim() : '')",
            unless = "#result == null || #result.content.isEmpty()"
    )
    public PageResponse<ProductResponse> getProductsByCategory(UUID categoryId, int page, int size, String key, String sort, String dir) {
        log.info("\"all-products-in-category: {}\" - Cache is empty and mysql database is hit", categoryId);
        Pageable pageable = pageable(page, size, sort, dir);
        Specification<Product> specification = Specification.allOf(
                ProductSpecification.ofCategory(categoryId),
                ProductSpecification.byKey(key)
        );
        Page<ProductResponse> products = productRepository.findAll(specification, pageable)
                .map(builder::productResponse);
        return buildPage(products);
    }

    @Caching(
            evict = {
                    @CacheEvict(value = "all-products", allEntries = true),
                    @CacheEvict(value = "products-by-model", allEntries = true),
                    @CacheEvict(value = "all-products-in-category", allEntries = true)
            }
    )
    @Transactional
    public ProductResponse updateProduct(UUID productId, @Valid UpdateRequest request) {
        Product product = productRepository.findByIdForUpdate(productId)
                .orElseThrow();

        if (request.price().compareTo(product.getPrice()) != 0)
            product.setPrice(request.price());
        if (request.quantity() != 0 && request.quantity() < 0)
            product.setUnits(request.quantity());

        Product updated = productRepository.save(product);
        return builder.productResponse(updated);
    }

    @Caching(
            evict = {
                    @CacheEvict(value = "all-products", allEntries = true),
                    @CacheEvict(value = "products-by-model", allEntries = true),
                    @CacheEvict(value = "all-products-in-category", allEntries = true)
            }
    )
    @Transactional
    public void deleteProduct(UUID productId) {
        Product product = productRepository.findByIdForUpdate(productId)
                .orElseThrow();
        productRepository.delete(product);
    }
}