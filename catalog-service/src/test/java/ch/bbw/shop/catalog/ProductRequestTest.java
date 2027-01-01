package ch.bbw.shop.catalog;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ProductRequestTest {

	private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

	@Test
	void validProductHasNoErrors() {
		assertThat(errors("T-Shirt", "19.90")).isEmpty();
	}

	@ParameterizedTest
	@ValueSource(strings = { "0", "0.00", "-1", "-0.01" })
	void priceMustBeGreaterThanZero(String price) {
		assertThat(errors("T-Shirt", price)).containsExactly("Preis muss grösser als 0 sein");
	}

	@Test
	void smallestPriceIsOneRappen() {
		assertThat(errors("T-Shirt", "0.01")).isEmpty();
	}

	@Test
	void priceHasAtMostTwoDecimals() {
		assertThat(errors("T-Shirt", "19.999")).containsExactly("Preis darf höchstens 2 Nachkommastellen haben");
	}

	@Test
	void priceIsRequired() {
		assertThat(messages(new ProductRequest("T-Shirt", null, null, null))).containsExactly("Preis fehlt");
	}

	@ParameterizedTest
	@ValueSource(strings = { "", "   " })
	void nameMustNotBeBlank(String name) {
		assertThat(errors(name, "19.90")).containsExactly("Name fehlt");
	}

	@Test
	void nameHasAtMost100Characters() {
		assertThat(errors("x".repeat(100), "19.90")).isEmpty();
		assertThat(errors("x".repeat(101), "19.90")).containsExactly("Name ist zu lang");
	}

	private Set<String> errors(String name, String price) {
		return messages(new ProductRequest(name, "Beschreibung", new BigDecimal(price), Map.of("Grösse", "M")));
	}

	private Set<String> messages(ProductRequest request) {
		return validator.validate(request).stream()
				.map(ConstraintViolation::getMessage)
				.collect(Collectors.toSet());
	}

}
