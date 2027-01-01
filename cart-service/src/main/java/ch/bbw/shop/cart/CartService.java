package ch.bbw.shop.cart;

import java.util.UUID;

import org.springframework.stereotype.Service;

@Service
public class CartService {

	private final CartRepository repository;
	private final ProductLookup productLookup;

	public CartService(CartRepository repository, ProductLookup productLookup) {
		this.repository = repository;
		this.productLookup = productLookup;
	}

	public Cart getCart(UUID customerId) {
		return repository.findByCustomerId(customerId).orElseGet(() -> new Cart(customerId));
	}

	public Cart addItem(UUID customerId, String productId, int quantity) {
		Product product = productLookup.find(productId);
		Cart cart = getCart(customerId);
		cart.add(product, quantity);
		repository.save(cart);
		return cart;
	}

	public void removeItem(UUID customerId, String productId) {
		Cart cart = getCart(customerId);
		if (!cart.remove(productId)) {
			throw new ItemNotFoundException();
		}
		repository.save(cart);
	}

}
