package ch.bbw.shop.order;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.KafkaException;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
public class OrderEventPublisher {

	private static final Logger log = LoggerFactory.getLogger(OrderEventPublisher.class);

	private final KafkaTemplate<String, Object> kafkaTemplate;

	public OrderEventPublisher(KafkaTemplate<String, Object> kafkaTemplate) {
		this.kafkaTemplate = kafkaTemplate;
	}

	// Ohne Kafka bleibt die Bestellung gespeichert, aber auf PENDING
	public void orderPlaced(OrderPlacedEvent event) {
		try {
			kafkaTemplate.send(KafkaTopics.ORDER_PLACED, event.orderId().toString(), event)
					.whenComplete((result, error) -> {
						if (error != null) {
							logError(event, error);
						}
					});
		}
		catch (KafkaException e) {
			logError(event, e);
		}
	}

	private void logError(OrderPlacedEvent event, Throwable error) {
		log.error("order-placed für Bestellung {} konnte nicht gesendet werden", event.orderId(), error);
	}

}
