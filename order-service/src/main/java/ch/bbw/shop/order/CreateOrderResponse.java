package ch.bbw.shop.order;

import java.math.BigDecimal;
import java.util.UUID;

public record CreateOrderResponse(UUID id, OrderStatus status, BigDecimal total) {
}
