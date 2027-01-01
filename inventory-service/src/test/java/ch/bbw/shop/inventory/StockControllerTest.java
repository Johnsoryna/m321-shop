package ch.bbw.shop.inventory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
class StockControllerTest {

	@Autowired
	MockMvc mockMvc;

	@Autowired
	StockRepository repository;

	// Jeder Test hat sein eigenes Produkt, damit sich die Tests nicht in die Quere kommen
	private final String productId = "test-" + UUID.randomUUID();

	@Test
	void sampleProductsHaveStockAfterMigration() throws Exception {
		mockMvc.perform(get("/inventory/p-1001"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.productId").value("p-1001"))
				.andExpect(jsonPath("$.quantity").value(25));
	}

	@Test
	void stockCanBeSetAndRead() throws Exception {
		setStock(productId, "10")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.productId").value(productId))
				.andExpect(jsonPath("$.quantity").value(10));

		mockMvc.perform(get("/inventory/{id}", productId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.quantity").value(10));
	}

	@Test
	void settingStockAgainReplacesTheOldValue() throws Exception {
		setStock(productId, "10");
		setStock(productId, "3").andExpect(status().isOk());

		mockMvc.perform(get("/inventory/{id}", productId)).andExpect(jsonPath("$.quantity").value(3));
		assertThat(repository.findAll()).filteredOn(stock -> stock.getProductId().equals(productId)).hasSize(1);
	}

	@Test
	void stockCanBeSetToZero() throws Exception {
		setStock(productId, "0").andExpect(status().isOk());

		mockMvc.perform(get("/inventory/{id}", productId)).andExpect(jsonPath("$.quantity").value(0));
	}

	@Test
	void unknownProductReturns404() throws Exception {
		mockMvc.perform(get("/inventory/{id}", productId))
				.andExpect(status().isNotFound())
				.andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.detail").value("Für " + productId + " gibt es keinen Bestand"));
	}

	@Test
	void negativeStockReturns400AndChangesNothing() throws Exception {
		setStock(productId, "10");

		setStock(productId, "-1")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.detail").value("Bestand darf nicht negativ sein"));

		mockMvc.perform(get("/inventory/{id}", productId)).andExpect(jsonPath("$.quantity").value(10));
	}

	@ParameterizedTest
	@ValueSource(strings = { "{}", "{\"quantity\": null}", "{\"quantity\": \"viel\"}" })
	void missingOrInvalidQuantityReturns400(String body) throws Exception {
		mockMvc.perform(put("/inventory/{id}", productId).contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isBadRequest());

		assertThat(repository.existsById(productId)).isFalse();
	}

	@Test
	void tooLongProductIdReturns400() throws Exception {
		setStock("x".repeat(101), "10")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.detail").value("Produkt-ID ist zu lang"));
	}

	private ResultActions setStock(String id, String quantity) throws Exception {
		return mockMvc.perform(put("/inventory/{id}", id).contentType(MediaType.APPLICATION_JSON).content("""
				{"quantity": %s}
				""".formatted(quantity)));
	}

}
