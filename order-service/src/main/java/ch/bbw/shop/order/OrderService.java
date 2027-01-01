package ch.bbw.shop.order;

import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderService {

	private static final Logger log = LoggerFactory.getLogger(OrderService.class);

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

	public List<Order> findAll(UUID customerId) {
		return repository.findByCustomerIdOrderByCreatedAtDesc(customerId);
	}

	public Order find(UUID orderId, UUID customerId) {
		return repository.findByIdAndCustomerId(orderId, customerId).orElseThrow(OrderNotFoundException::new);
	}

	@Transactional
	public void applyStockResult(UUID orderId, StockStatus stockStatus) {
		Order order = repository.findById(orderId).orElse(null);
		if (order == null) {
			log.warn("stock-result für unbekannte Bestellung {}", orderId);
			return;
		}
		if (order.getStatus() != OrderStatus.PENDING) {
			log.info("Bestellung {} ist schon {}, Event wird ignoriert", orderId, order.getStatus());
			return;
		}
		if (stockStatus == StockStatus.OK) {
			order.confirm();
		}
		else {
			order.reject();
		}
	}

}
