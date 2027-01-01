package ch.bbw.shop.order;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.kafka.KafkaException;
import org.springframework.kafka.core.KafkaTemplate;

class OrderEventPublisherTest {

	private final KafkaTemplate<String, Object> kafkaTemplate = mock();
	private final OrderEventPublisher publisher = new OrderEventPublisher(kafkaTemplate);

	@Test
	void orderIsAcceptedWhenKafkaIsDown() {
		when(kafkaTemplate.send(any(), any(), any())).thenThrow(new KafkaException("Kafka nicht erreichbar"));
		var event = new OrderPlacedEvent(UUID.randomUUID(), UUID.randomUUID(),
				List.of(new OrderPlacedEvent.Item("p1", 2)));

		assertThatCode(() -> publisher.orderPlaced(event)).doesNotThrowAnyException();
		verify(kafkaTemplate).send("order-placed", event.orderId().toString(), event);
	}

}
