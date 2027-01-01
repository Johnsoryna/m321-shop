package ch.bbw.shop.order;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
class OrderQueryTest {

	@Autowired
	MockMvc mockMvc;

	@Autowired
	OrderRepository repository;

	private final UUID anna = UUID.randomUUID();
	private final UUID ben = UUID.randomUUID();

	@Test
	void listContainsOnlyOwnOrdersNewestFirst() throws Exception {
		Order first = saveOrder(anna);
		Order second = saveOrder(anna);
		saveOrder(ben);

		mockMvc.perform(get("/orders").header("X-Customer-Id", anna))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(2))
				.andExpect(jsonPath("$[0].id").value(second.getId().toString()))
				.andExpect(jsonPath("$[1].id").value(first.getId().toString()));
	}

	@Test
	void ownOrderIsShownWithItems() throws Exception {
		Order order = saveOrder(anna);

		mockMvc.perform(get("/orders/{id}", order.getId()).header("X-Customer-Id", anna))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("PENDING"))
				.andExpect(jsonPath("$.total").value(39.80))
				.andExpect(jsonPath("$.items[0].name").value("T-Shirt"))
				.andExpect(jsonPath("$.items[0].quantity").value(2));
	}

	@Test
	void orderOfAnotherCustomerReturns404() throws Exception {
		Order order = saveOrder(ben);

		mockMvc.perform(get("/orders/{id}", order.getId()).header("X-Customer-Id", anna))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.detail").value("Bestellung gibt es nicht"));
	}

	private Order saveOrder(UUID customerId) {
		var item = new OrderItem("p1", "T-Shirt", new BigDecimal("19.90"), 2);
		return repository.save(new Order(customerId, List.of(item)));
	}

}
