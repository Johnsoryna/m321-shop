package ch.bbw.shop.order;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;

@Service
public class OrderService {

	private final OrderRepository repository;
	private final OrderEventPublisher eventPublisher;

	public OrderService(OrderRepository repository, OrderEventPublisher eventPublisher) {
		this.repository = repository;
		this.eventPublisher = eventPublisher;
	}

	public Order create(UUID customerId, List<OrderItem> items) {
		Order order = repository.save(new Order(customerId, items));
		eventPublisher.orderPlaced(OrderPlacedEvent.from(order));
		return order;
	}

}
