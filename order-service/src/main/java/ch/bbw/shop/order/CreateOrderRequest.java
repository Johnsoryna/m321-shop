package ch.bbw.shop.order;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record CreateOrderRequest(
		@NotNull(message = "Kunde fehlt") UUID customerId,
		@NotEmpty(message = "Bestellung hat keine Produkte") List<@Valid Item> items) {

	public record Item(
			@NotBlank(message = "Produkt fehlt") @Size(max = 100, message = "Produkt-ID ist zu lang") String productId,
			@NotBlank(message = "Name fehlt") @Size(max = 255, message = "Name ist zu lang") String name,
			@NotNull(message = "Preis fehlt") @PositiveOrZero(message = "Preis darf nicht negativ sein") @Digits(integer = 8, fraction = 2, message = "Preis darf höchstens 2 Nachkommastellen haben") BigDecimal unitPrice,
			@Min(value = 1, message = "Menge muss mindestens 1 sein") int quantity) {
	}

	List<OrderItem> toOrderItems() {
		return items.stream()
				.map(item -> new OrderItem(item.productId(), item.name(), item.unitPrice(), item.quantity()))
				.toList();
	}

}
