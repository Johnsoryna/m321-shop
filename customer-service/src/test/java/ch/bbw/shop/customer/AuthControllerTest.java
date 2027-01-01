package ch.bbw.shop.customer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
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
class AuthControllerTest {

	@Autowired
	MockMvc mockMvc;

	@Autowired
	CustomerRepository repository;

	@BeforeEach
	void deleteTestCustomer() {
		repository.findByEmail("anna@shop.ch").ifPresent(repository::delete);
	}

	@Test
	void registerAndLogin() throws Exception {
		register("anna@shop.ch", "geheim123", "Anna")
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.email").value("anna@shop.ch"))
				.andExpect(content().string(Matchers.not(containsString("assword"))));

		login("anna@shop.ch", "geheim123")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.token").isNotEmpty())
				.andExpect(jsonPath("$.expiresIn").value(3600));

		assertThat(repository.findByEmail("anna@shop.ch")).get()
				.extracting(Customer::getPasswordHash).asString().startsWith("$2");
	}

	@Test
	void registerWithUsedEmailReturns409() throws Exception {
		register("anna@shop.ch", "geheim123", "Anna");

		register("anna@shop.ch", "anderes123", "Anna 2").andExpect(status().isConflict());
	}

	@ParameterizedTest
	@CsvSource({
			"keine-email, geheim123, Anna",
			"anna@shop.ch, kurz123, Anna",
			"anna@shop.ch, geheim123, ''" })
	void registerWithInvalidDataReturns400(String email, String password, String name) throws Exception {
		register(email, password, name)
				.andExpect(status().isBadRequest())
				.andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));

		assertThat(repository.existsByEmail(email)).isFalse();
	}

	@Test
	void passwordOfBlanksReturns400() throws Exception {
		register("anna@shop.ch", "        ", "Anna")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.detail").value("Passwort fehlt"));
	}

	@Test
	void passwordOver72BytesReturns400() throws Exception {
		// ä braucht 2 Bytes, das sind also 80
		register("anna@shop.ch", "ä".repeat(40), "Anna")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.detail").value("Passwort ist zu lang"));

		assertThat(repository.existsByEmail("anna@shop.ch")).isFalse();
	}

	@Test
	void passwordWith72BytesWorks() throws Exception {
		register("anna@shop.ch", "ä".repeat(36), "Anna").andExpect(status().isCreated());

		login("anna@shop.ch", "ä".repeat(36)).andExpect(status().isOk());
	}

	@Test
	void wrongPasswordAndUnknownEmailGiveSameAnswer() throws Exception {
		register("anna@shop.ch", "geheim123", "Anna");

		login("anna@shop.ch", "falsch123")
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.detail").value("E-Mail oder Passwort ist falsch"));
		login("niemand@shop.ch", "geheim123")
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.detail").value("E-Mail oder Passwort ist falsch"));
	}

	@Test
	void adminFromMigrationCanLogin() throws Exception {
		login("admin@shop.ch", "admin1234").andExpect(status().isOk());

		assertThat(repository.findByEmail("admin@shop.ch")).get()
				.extracting(Customer::getRole).isEqualTo(Role.ADMIN);
	}

	private ResultActions register(String email, String password, String name) throws Exception {
		return mockMvc.perform(post("/auth/register").contentType(MediaType.APPLICATION_JSON).content("""
				{"email": "%s", "password": "%s", "name": "%s"}
				""".formatted(email, password, name)));
	}

	private ResultActions login(String email, String password) throws Exception {
		return mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
				{"email": "%s", "password": "%s"}
				""".formatted(email, password)));
	}

}
