package ch.bbw.shop.cart;

import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.serverError;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import com.github.tomakehurst.wiremock.client.ResponseDefinitionBuilder;
import com.github.tomakehurst.wiremock.client.WireMock;
import com.github.tomakehurst.wiremock.junit5.WireMockExtension;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
class CatalogLookupTest {

	private static final String SHIRT = """
			{"id": "p-1001", "name": "T-Shirt", "description": "Blau", "price": 19.90}
			""";

	@RegisterExtension
	static WireMockExtension catalog = WireMockExtension.newInstance()
			.options(wireMockConfig().dynamicPort())
			.build();

	@DynamicPropertySource
	static void catalogUrl(DynamicPropertyRegistry registry) {
		registry.add("spring.cloud.openfeign.client.config.catalog-service.url", catalog::baseUrl);
	}

	@Autowired
	MockMvc mockMvc;

	@Autowired
	CircuitBreakerRegistry circuitBreakers;

	private final UUID customerId = UUID.randomUUID();

	@BeforeEach
	void closeCircuitBreakers() {
		circuitBreakers.getAllCircuitBreakers().forEach(CircuitBreaker::reset);
	}

	@Test
	void nameAndPriceComeFromCatalog() throws Exception {
		catalogAnswers(okJson(SHIRT));

		addShirt()
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.items[0].name").value("T-Shirt"))
				.andExpect(jsonPath("$.items[0].unitPrice").value(19.90))
				.andExpect(jsonPath("$.total").value(39.80));
	}

	@Test
	void unknownProductReturns404() throws Exception {
		catalogAnswers(WireMock.notFound());

		addShirt()
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.detail").value("Produkt gibt es nicht"));
		expectQuantityInCart(0);
	}

	@Test
	void unknownProductDoesNotOpenTheCircuitBreaker() throws Exception {
		catalogAnswers(WireMock.notFound());
		for (int i = 0; i < 20; i++) {
			addShirt().andExpect(status().isNotFound());
		}

		catalogAnswers(okJson(SHIRT));

		addShirt().andExpect(status().isOk());
	}

	@Test
	void fallbackWhenCatalogHasAnError() throws Exception {
		catalogAnswers(okJson(SHIRT));
		addShirt().andExpect(status().isOk());

		catalogAnswers(serverError());

		expectFallback(addShirt());
		expectQuantityInCart(2);
	}

	@Test
	void fallbackWhenCatalogIsTooSlow() throws Exception {
		catalogAnswers(okJson(SHIRT).withFixedDelay(4000));

		expectFallback(addShirt());
		expectQuantityInCart(0);
	}

	@Test
	void openCircuitBreakerDoesNotCallTheCatalog() throws Exception {
		catalogAnswers(serverError());
		for (int i = 0; i < 20; i++) {
			expectFallback(addShirt());
		}

		catalog.resetRequests();
		expectFallback(addShirt());

		catalog.verify(0, getRequestedFor(urlEqualTo("/products/p-1001")));
	}

	private void catalogAnswers(ResponseDefinitionBuilder response) {
		catalog.stubFor(get(urlEqualTo("/products/p-1001")).willReturn(response));
	}

	private ResultActions addShirt() throws Exception {
		return mockMvc.perform(post("/cart/items").header("X-Customer-Id", customerId)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"productId": "p-1001", "quantity": 2}
						"""));
	}

	private void expectFallback(ResultActions result) throws Exception {
		result.andExpect(status().isServiceUnavailable())
				.andExpect(jsonPath("$.detail").value("Produkt kann gerade nicht hinzugefügt werden"));
	}

	private void expectQuantityInCart(int quantity) throws Exception {
		ResultActions cart = mockMvc.perform(MockMvcRequestBuilders.get("/cart").header("X-Customer-Id", customerId));
		if (quantity == 0) {
			cart.andExpect(jsonPath("$.items").isEmpty());
		}
		else {
			cart.andExpect(jsonPath("$.items[0].quantity").value(quantity));
		}
	}

}
