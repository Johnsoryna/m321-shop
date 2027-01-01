package ch.bbw.shop.cart;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
class CartControllerTest {

	@Autowired
	MockMvc mockMvc;

	@Autowired
	StringRedisTemplate redis;

	@MockitoBean
	ProductLookup productLookup;

	private final UUID customerId = UUID.randomUUID();

	@BeforeEach
	void setUp() {
		when(productLookup.find("p1")).thenReturn(new Product("p1", "T-Shirt", new BigDecimal("19.90")));
	}

	@Test
	void newCustomerHasEmptyCart() throws Exception {
		getCart(customerId)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.items").isEmpty())
				.andExpect(jsonPath("$.total").value(0));
	}

	@Test
	void addedItemsAreSaved() throws Exception {
		addItem("p1", 2).andExpect(status().isOk());
		addItem("p1", 1).andExpect(status().isOk());

		getCart(customerId)
				.andExpect(jsonPath("$.items.length()").value(1))
				.andExpect(jsonPath("$.items[0].name").value("T-Shirt"))
				.andExpect(jsonPath("$.items[0].quantity").value(3))
				.andExpect(jsonPath("$.total").value(59.70));
	}

	@Test
	void otherCustomerDoesNotSeeTheCart() throws Exception {
		addItem("p1", 2);

		getCart(UUID.randomUUID()).andExpect(jsonPath("$.items").isEmpty());
	}

	@ParameterizedTest
	@ValueSource(ints = { 0, -1 })
	void invalidQuantityReturns400(int quantity) throws Exception {
		addItem("p1", quantity)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.detail").value("Menge muss mindestens 1 sein"));

		getCart(customerId).andExpect(jsonPath("$.items").isEmpty());
	}

	@Test
	void moreThan1000InTotalReturns400() throws Exception {
		addItem("p1", 1000).andExpect(status().isOk());

		addItem("p1", 1)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.detail").value("Menge darf höchstens 1000 sein"));

		getCart(customerId).andExpect(jsonPath("$.items[0].quantity").value(1000));
	}

	@Test
	void removeItem() throws Exception {
		addItem("p1", 2);

		removeItem("p1").andExpect(status().isNoContent());

		getCart(customerId).andExpect(jsonPath("$.items").isEmpty());
	}

	@Test
	void removeUnknownItemReturns404() throws Exception {
		removeItem("p1").andExpect(status().isNotFound());
	}

	@Test
	void requestWithoutCustomerIdReturns400() throws Exception {
		mockMvc.perform(get("/cart")).andExpect(status().isBadRequest());
	}

	@Test
	void everyChangeRenewsTheExpiry() throws Exception {
		String key = "cart:" + customerId;
		addItem("p1", 1);
		redis.expire(key, Duration.ofMinutes(1));

		addItem("p1", 1);

		assertThat(redis.getExpire(key)).isBetween(Duration.ofDays(6).toSeconds(), Duration.ofDays(7).toSeconds());
	}

	private ResultActions getCart(UUID customer) throws Exception {
		return mockMvc.perform(get("/cart").header("X-Customer-Id", customer));
	}

	private ResultActions addItem(String productId, int quantity) throws Exception {
		return mockMvc.perform(post("/cart/items").header("X-Customer-Id", customerId)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"productId": "%s", "quantity": %d}
						""".formatted(productId, quantity)));
	}

	private ResultActions removeItem(String productId) throws Exception {
		return mockMvc.perform(delete("/cart/items/{id}", productId).header("X-Customer-Id", customerId));
	}

}
