package ch.bbw.shop.order;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class StockResultListener {

	private final OrderService orderService;

	public StockResultListener(OrderService orderService) {
		this.orderService = orderService;
	}

	@KafkaListener(topics = KafkaTopics.STOCK_RESULT, groupId = "order-service")
	void onStockResult(StockResultEvent event) {
		orderService.applyStockResult(event.orderId(), event.status());
	}

}
