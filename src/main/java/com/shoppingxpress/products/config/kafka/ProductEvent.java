package com.shoppingxpress.products.config.kafka;

import java.util.UUID;

public record ProductEvent(
      String eventId,
      EventType eventType,
      UUID productId
) {

}
