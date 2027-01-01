package ch.bbw.shop.order;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.core.KafkaTemplate;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
class StockResultListenerTest {

	@Autowired
	OrderRepository repository;

	@Autowired
	KafkaTemplate<String, Object> kafkaTemplate;

	@Test
	void okConfirmsTheOrder() {
		UUID orderId = saveOrder();

		sendStockResult(orderId, "OK");

		waitForStatus(orderId, OrderStatus.CONFIRMED);
	}

	@Test
	void insufficientStockRejectsTheOrder() {
		UUID orderId = saveOrder();

		sendStockResult(orderId, "INSUFFICIENT_STOCK");

		waitForStatus(orderId, OrderStatus.REJECTED);
	}

	@Test
	void secondEventDoesNotChangeTheStatus() {
		UUID orderId = saveOrder();
		UUID nextOrderId = saveOrder();

		sendStockResult(orderId, "OK");
		sendStockResult(orderId, "INSUFFICIENT_STOCK");
		sendStockResult(nextOrderId, "OK");

		// Wenn die nächste Bestellung fertig ist, wurde das doppelte Event schon verarbeitet
		waitForStatus(nextOrderId, OrderStatus.CONFIRMED);
		assertThat(statusOf(orderId)).isEqualTo(OrderStatus.CONFIRMED);
	}

	@Test
	void unknownOrderIsIgnored() {
		UUID orderId = saveOrder();

		sendStockResult(UUID.randomUUID(), "OK");
		sendStockResult(orderId, "OK");

		waitForStatus(orderId, OrderStatus.CONFIRMED);
	}

	private UUID saveOrder() {
		var item = new OrderItem("p1", "T-Shirt", new BigDecimal("19.90"), 2);
		return repository.save(new Order(UUID.randomUUID(), List.of(item))).getId();
	}

	private void sendStockResult(UUID orderId, String status) {
		kafkaTemplate.send("stock-result", orderId.toString(), Map.of(
				"orderId", orderId,
				"customerId", UUID.randomUUID(),
				"status", status,
				"items", List.of(Map.of("productId", "p1", "quantity", 2))));
	}

	private void waitForStatus(UUID orderId, OrderStatus status) {
		await().atMost(Duration.ofSeconds(8)).untilAsserted(() -> assertThat(statusOf(orderId)).isEqualTo(status));
	}

	private OrderStatus statusOf(UUID orderId) {
		return repository.findById(orderId).orElseThrow().getStatus();
	}

}
