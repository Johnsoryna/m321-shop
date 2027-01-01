package ch.bbw.shop.cart;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonCreator;

public class Cart {

	public static final int MAX_QUANTITY = 1000;

	private final UUID customerId;

	private final List<CartItem> items;

	public Cart(UUID customerId) {
		this(customerId, List.of());
	}

	@JsonCreator
	public Cart(UUID customerId, List<CartItem> items) {
		this.customerId = customerId;
		this.items = new ArrayList<>(items);
	}

	public void add(Product product, int quantity) {
		if (quantity < 1) {
			throw new InvalidQuantityException("Menge muss mindestens 1 sein");
		}
		for (int i = 0; i < items.size(); i++) {
			CartItem item = items.get(i);
			if (item.productId().equals(product.id())) {
				items.set(i, toItem(product, item.quantity() + quantity));
				return;
			}
		}
		items.add(toItem(product, quantity));
	}

	public boolean remove(String productId) {
		return items.removeIf(item -> item.productId().equals(productId));
	}

	public BigDecimal total() {
		return items.stream().map(CartItem::subtotal).reduce(BigDecimal.ZERO, BigDecimal::add);
	}

	public UUID getCustomerId() {
		return customerId;
	}

	public List<CartItem> getItems() {
		return items;
	}

	private CartItem toItem(Product product, int quantity) {
		if (quantity > MAX_QUANTITY) {
			throw new InvalidQuantityException("Menge darf höchstens " + MAX_QUANTITY + " sein");
		}
		return new CartItem(product.id(), product.name(), product.price(), quantity);
	}

}
