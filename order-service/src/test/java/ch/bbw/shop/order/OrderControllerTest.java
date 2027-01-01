package ch.bbw.shop.order;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.jayway.jsonpath.JsonPath;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
class OrderControllerTest {

	@Autowired
	MockMvc mockMvc;

	@Autowired
	OrderRepository repository;

	@Autowired
	ConsumerFactory<String, String> consumerFactory;

	private final UUID customerId = UUID.randomUUID();

	@Test
	void orderIsSavedAndSentToKafka() throws Exception {
		String response = createOrder("""
				[{"productId": "p1", "name": "T-Shirt", "unitPrice": 19.90, "quantity": 2},
				 {"productId": "p2", "name": "Mütze", "unitPrice": 12.50, "quantity": 1}]
				""")
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.status").value("PENDING"))
				.andExpect(jsonPath("$.total").value(52.30))
				.andReturn().getResponse().getContentAsString();
		String orderId = JsonPath.read(response, "$.id");

		Order order = repository.findById(UUID.fromString(orderId)).orElseThrow();
		assertThat(order.getCustomerId()).isEqualTo(customerId);
		assertThat(order.getStatus()).isEqualTo(OrderStatus.PENDING);
		assertThat(order.getTotal()).isEqualByComparingTo("52.30");
		assertThat(order.getItems()).extracting(OrderItem::productId).containsExactlyInAnyOrder("p1", "p2");

		ConsumerRecord<String, String> event = waitForEvent(orderId);
		assertThat(event.headers().lastHeader("__TypeId__")).isNull();
		assertThat((String) JsonPath.read(event.value(), "$.orderId")).isEqualTo(orderId);
		assertThat((String) JsonPath.read(event.value(), "$.customerId")).isEqualTo(customerId.toString());
		assertThat((List<Integer>) JsonPath.read(event.value(), "$.items[?(@.productId == 'p1')].quantity"))
				.containsExactly(2);
		assertThat((List<Integer>) JsonPath.read(event.value(), "$.items[?(@.productId == 'p2')].quantity"))
				.containsExactly(1);
	}

	@Test
	void locationPointsToTheOrder() throws Exception {
		ResultActions result = createOrder("""
				[{"productId": "p1", "name": "T-Shirt", "unitPrice": 19.90, "quantity": 2}]
				""");
		String orderId = JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$.id");

		result.andExpect(header().string("Location", "/orders/" + orderId));
	}

	@Test
	void orderWithoutItemsReturns400() throws Exception {
		createOrder("[]")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.detail").value("Bestellung hat keine Produkte"));
	}

	@ParameterizedTest
	@ValueSource(ints = { 0, -1 })
	void invalidQuantityReturns400(int quantity) throws Exception {
		long before = repository.count();

		createOrder("""
				[{"productId": "p1", "name": "T-Shirt", "unitPrice": 19.90, "quantity": %d}]
				""".formatted(quantity))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.detail").value("Menge muss mindestens 1 sein"));

		assertThat(repository.count()).isEqualTo(before);
	}

	@Test
	void tooLongValuesReturn400() throws Exception {
		createOrder("""
				[{"productId": "%s", "name": "T-Shirt", "unitPrice": 19.90, "quantity": 1}]
				""".formatted("x".repeat(101)))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.detail").value("Produkt-ID ist zu lang"));
		createOrder("""
				[{"productId": "p1", "name": "%s", "unitPrice": 19.90, "quantity": 1}]
				""".formatted("x".repeat(256)))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.detail").value("Name ist zu lang"));
	}

	@Test
	void priceWithThreeDecimalsReturns400() throws Exception {
		createOrder("""
				[{"productId": "p1", "name": "T-Shirt", "unitPrice": 19.999, "quantity": 2}]
				""")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.detail").value("Preis darf höchstens 2 Nachkommastellen haben"));
	}

	private ResultActions createOrder(String items) throws Exception {
		return mockMvc.perform(post("/orders").contentType(MediaType.APPLICATION_JSON).content("""
				{"customerId": "%s", "items": %s}
				""".formatted(customerId, items)));
	}

	private ConsumerRecord<String, String> waitForEvent(String orderId) {
		List<ConsumerRecord<String, String>> found = new ArrayList<>();
		try (var consumer = consumerFactory.createConsumer("test-" + orderId, null)) {
			consumer.subscribe(List.of("order-placed"));
			await().pollInSameThread().atMost(Duration.ofSeconds(20)).until(() -> {
				consumer.poll(Duration.ofMillis(200)).forEach(event -> {
					if (orderId.equals(event.key())) {
						found.add(event);
					}
				});
				return !found.isEmpty();
			});
		}
		return found.getFirst();
	}

}
