package ch.bbw.shop.order;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record CreateOrderRequest(
		@NotNull(message = "Kunde fehlt") UUID customerId,
		@NotEmpty(message = "Bestellung hat keine Produkte") List<@Valid Item> items) {

	public record Item(
			@NotBlank(message = "Produkt fehlt") String productId,
			@NotBlank(message = "Name fehlt") String name,
			@NotNull(message = "Preis fehlt") @PositiveOrZero(message = "Preis darf nicht negativ sein") BigDecimal unitPrice,
			@Min(value = 1, message = "Menge muss mindestens 1 sein") int quantity) {
	}

	List<OrderItem> toOrderItems() {
		return items.stream()
				.map(item -> new OrderItem(item.productId(), item.name(), item.unitPrice(), item.quantity()))
				.toList();
	}

}
