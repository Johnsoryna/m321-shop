package ch.bbw.shop.catalog;

import java.math.BigDecimal;
import java.util.Map;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ProductRequest(
		@NotBlank(message = "Name fehlt") @Size(max = 100, message = "Name ist zu lang") String name,
		@Size(max = 2000, message = "Beschreibung ist zu lang") String description,
		@NotNull(message = "Preis fehlt") @DecimalMin(value = "0.01", message = "Preis muss grösser als 0 sein") @Digits(integer = 8, fraction = 2, message = "Preis darf höchstens 2 Nachkommastellen haben") BigDecimal price,
		Map<String, String> attributes) {
}
