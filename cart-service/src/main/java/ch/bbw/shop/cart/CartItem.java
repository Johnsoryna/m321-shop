package ch.bbw.shop.cart;

import java.math.BigDecimal;

public record CartItem(String productId, String name, BigDecimal unitPrice, int quantity) {

	BigDecimal subtotal() {
		return unitPrice.multiply(BigDecimal.valueOf(quantity));
	}

}
