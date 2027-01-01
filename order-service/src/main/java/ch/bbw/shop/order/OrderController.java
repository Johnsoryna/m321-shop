package ch.bbw.shop.order;

import java.net.URI;
import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/orders")
public class OrderController {

	private static final String CUSTOMER_ID = "X-Customer-Id";

	private final OrderService orderService;

	public OrderController(OrderService orderService) {
		this.orderService = orderService;
	}

	// Wird nur vom cart-service aufgerufen, nicht über das Gateway
	@PostMapping
	public ResponseEntity<CreateOrderResponse> create(@Valid @RequestBody CreateOrderRequest request) {
		Order order = orderService.create(request.customerId(), request.toOrderItems());
		return ResponseEntity.created(URI.create("/orders/" + order.getId()))
				.body(new CreateOrderResponse(order.getId(), order.getStatus(), order.getTotal()));
	}

	@GetMapping
	public List<OrderResponse> findAll(@RequestHeader(CUSTOMER_ID) UUID customerId) {
		return orderService.findAll(customerId).stream().map(OrderResponse::from).toList();
	}

	@GetMapping("/{id}")
	public OrderResponse find(@PathVariable UUID id, @RequestHeader(CUSTOMER_ID) UUID customerId) {
		return OrderResponse.from(orderService.find(id, customerId));
	}

}
