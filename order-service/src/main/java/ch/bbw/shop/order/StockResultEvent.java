package ch.bbw.shop.order;

import java.util.UUID;

// customerId und items sind auch im Event, der order-service braucht sie aber nicht
public record StockResultEvent(UUID orderId, StockStatus status) {
}
