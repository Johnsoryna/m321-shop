package ch.bbw.shop.cart;

import java.math.BigDecimal;
import java.util.List;

public record CartResponse(List<CartItem> items, BigDecimal total) {

	static CartResponse from(Cart cart) {
		return new CartResponse(cart.getItems(), cart.total());
	}

}
