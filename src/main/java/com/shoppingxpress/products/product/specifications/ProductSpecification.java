package com.shoppingxpress.products.product.specifications;

import com.shoppingxpress.products.product.domain.Product;
import org.springframework.data.jpa.domain.Specification;

import java.util.UUID;

public class ProductSpecification {

    public static Specification<Product> byKey(String key) {
        return (root, query, builder) -> {
            if (key == null || key.isBlank())
                return null;
            return builder.or(
                    builder.equal(root.get("name"), key),
                    builder.equal(root.get("model"), key)
            );
        };
    }

    public static Specification<Product> ofCategory(UUID categoryId) {
        return (rt, cq, cb) -> {
            if (categoryId == null)
                return null;

            return cb.equal(rt.get("category_id"), categoryId);
        };
    }

}
