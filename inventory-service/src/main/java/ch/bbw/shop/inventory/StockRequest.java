package ch.bbw.shop.inventory;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record StockRequest(
		@NotNull(message = "Bestand fehlt") @Min(value = 0, message = "Bestand darf nicht negativ sein") Integer quantity) {
}
