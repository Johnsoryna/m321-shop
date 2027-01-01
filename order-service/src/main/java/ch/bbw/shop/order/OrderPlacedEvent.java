package ch.bbw.shop.order;

import java.util.List;
import java.util.UUID;

public record OrderPlacedEvent(UUID orderId, UUID customerId, List<Item> items) {

	public record Item(String productId, int quantity) {
	}

	static OrderPlacedEvent from(Order order) {
		List<Item> items = order.getItems().stream()
				.map(item -> new Item(item.productId(), item.quantity()))
				.toList();
		return new OrderPlacedEvent(order.getId(), order.getCustomerId(), items);
	}

}
