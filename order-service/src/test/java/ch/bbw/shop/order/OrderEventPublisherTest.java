package ch.bbw.shop.order;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.serializer.JacksonJsonSerializer;

@ExtendWith(OutputCaptureExtension.class)
class OrderEventPublisherTest {

	// Auf diesem Port läuft kein Kafka
	private final DefaultKafkaProducerFactory<String, Object> producerFactory = new DefaultKafkaProducerFactory<>(
			Map.of(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, "localhost:1", ProducerConfig.MAX_BLOCK_MS_CONFIG, 500),
			new StringSerializer(), new JacksonJsonSerializer<>());

	@Test
	void errorIsOnlyLoggedWhenKafkaIsDown(CapturedOutput output) {
		var publisher = new OrderEventPublisher(new KafkaTemplate<>(producerFactory));
		var event = new OrderPlacedEvent(UUID.randomUUID(), UUID.randomUUID(),
				List.of(new OrderPlacedEvent.Item("p1", 2)));

		publisher.orderPlaced(event);

		await().atMost(Duration.ofSeconds(5)).untilAsserted(() -> assertThat(output)
				.contains("Bestellung " + event.orderId() + " konnte nicht gesendet werden"));
		producerFactory.destroy();
	}

}
