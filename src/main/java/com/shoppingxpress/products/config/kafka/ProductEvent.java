package com.shoppingxpress.products.config.kafka;

import java.math.BigDecimal;
import java.util.UUID;

public record ProductEvent(
      String eventId,
      EventType eventType,
      UUID productId,
      String productName,
      String productSku,
      String category,
      BigDecimal price,
      Long units,
      String supplier
) {

}
