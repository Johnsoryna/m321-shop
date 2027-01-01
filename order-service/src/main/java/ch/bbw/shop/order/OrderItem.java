package ch.bbw.shop.order;

import java.math.BigDecimal;

import jakarta.persistence.Embeddable;

@Embeddable
public record OrderItem(String productId, String name, BigDecimal unitPrice, int quantity) {

	BigDecimal subtotal() {
		return unitPrice.multiply(BigDecimal.valueOf(quantity));
	}

}
