package ch.bbw.shop.order;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopics {

	public static final String ORDER_PLACED = "order-placed";

	@Bean
	NewTopic orderPlacedTopic() {
		return TopicBuilder.name(ORDER_PLACED).partitions(1).replicas(1).build();
	}

}
