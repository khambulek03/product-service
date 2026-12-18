package com.shoppingxpress.products.product.dto;

import java.math.BigDecimal;

public record UpdateRequest(
        long quantity,
        BigDecimal price
) {
}
