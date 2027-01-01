package ch.bbw.shop.catalog;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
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
class ProductControllerTest {

	private static final String SHIRT = """
			{"name": "T-Shirt", "description": "Aus Baumwolle", "price": 19.90, "attributes": {"Grösse": "M"}}
			""";

	@Autowired
	MockMvc mockMvc;

	@Test
	void createdProductCanBeRead() throws Exception {
		String id = createShirt();

		mockMvc.perform(get("/products/{id}", id))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(id))
				.andExpect(jsonPath("$.name").value("T-Shirt"))
				.andExpect(jsonPath("$.description").value("Aus Baumwolle"))
				.andExpect(jsonPath("$.price").value(19.90))
				.andExpect(jsonPath("$.attributes.Grösse").value("M"));
	}

	@Test
	void createReturnsLocationOfTheProduct() throws Exception {
		ResultActions result = mockMvc.perform(post("/products").contentType(MediaType.APPLICATION_JSON).content(SHIRT))
				.andExpect(status().isCreated());
		String id = JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$.id");

		result.andExpect(header().string("Location", "/products/" + id));
	}

	@Test
	void listContainsCreatedProduct() throws Exception {
		String id = createShirt();

		mockMvc.perform(get("/products"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[*].id").value(hasItem(id)));
	}

	@Test
	void sampleProductsExistAfterStart() throws Exception {
		mockMvc.perform(get("/products/p-1001"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.name").isNotEmpty())
				.andExpect(jsonPath("$.price").isNumber());
	}

	@Test
	void unknownProductReturns404() throws Exception {
		mockMvc.perform(get("/products/gibt-es-nicht"))
				.andExpect(status().isNotFound())
				.andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.detail").value("Produkt gibt-es-nicht gibt es nicht"));
	}

	@Test
	void invalidProductReturns400AndIsNotSaved() throws Exception {
		mockMvc.perform(post("/products").contentType(MediaType.APPLICATION_JSON).content("""
				{"name": "Gratis-Artikel", "price": 0}
				"""))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.detail").value("Preis muss grösser als 0 sein"));

		mockMvc.perform(get("/products")).andExpect(jsonPath("$[*].name").value(not(hasItem("Gratis-Artikel"))));
	}

	@Test
	void updateChangesTheProduct() throws Exception {
		String id = createShirt();

		mockMvc.perform(put("/products/{id}", id).contentType(MediaType.APPLICATION_JSON).content("""
				{"name": "T-Shirt blau", "price": 24.50}
				"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(id));

		mockMvc.perform(get("/products/{id}", id))
				.andExpect(jsonPath("$.name").value("T-Shirt blau"))
				.andExpect(jsonPath("$.price").value(24.50))
				.andExpect(jsonPath("$.attributes").isEmpty());
	}

	@Test
	void updateOfUnknownProductReturns404AndCreatesNothing() throws Exception {
		mockMvc.perform(put("/products/neu-123").contentType(MediaType.APPLICATION_JSON).content(SHIRT))
				.andExpect(status().isNotFound());

		mockMvc.perform(get("/products/neu-123")).andExpect(status().isNotFound());
	}

	@Test
	void deletedProductIsGone() throws Exception {
		String id = createShirt();

		mockMvc.perform(delete("/products/{id}", id)).andExpect(status().isNoContent());

		mockMvc.perform(get("/products/{id}", id)).andExpect(status().isNotFound());
		mockMvc.perform(delete("/products/{id}", id)).andExpect(status().isNotFound());
	}

	private String createShirt() throws Exception {
		String response = mockMvc.perform(post("/products").contentType(MediaType.APPLICATION_JSON).content(SHIRT))
				.andExpect(status().isCreated())
				.andReturn().getResponse().getContentAsString();
		return JsonPath.read(response, "$.id");
	}

}
