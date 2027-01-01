package ch.bbw.shop.cart;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record AddItemRequest(
		@NotBlank(message = "Produkt fehlt") String productId,
		@Min(value = 1, message = "Menge muss mindestens 1 sein") @Max(value = Cart.MAX_QUANTITY, message = "Menge darf höchstens 1000 sein") int quantity) {
}
