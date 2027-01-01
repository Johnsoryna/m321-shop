package ch.bbw.shop.order;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.support.converter.RecordMessageConverter;
import org.springframework.kafka.support.converter.StringJacksonJsonMessageConverter;

@Configuration
public class KafkaTopics {

	public static final String ORDER_PLACED = "order-placed";
	public static final String STOCK_RESULT = "stock-result";

	@Bean
	NewTopic orderPlacedTopic() {
		return TopicBuilder.name(ORDER_PLACED).partitions(1).replicas(1).build();
	}

	@Bean
	NewTopic stockResultTopic() {
		return TopicBuilder.name(STOCK_RESULT).partitions(1).replicas(1).build();
	}

	// Wandelt das JSON in den Parameter-Typ vom Listener um
	@Bean
	RecordMessageConverter jsonConverter() {
		return new StringJacksonJsonMessageConverter();
	}

}
