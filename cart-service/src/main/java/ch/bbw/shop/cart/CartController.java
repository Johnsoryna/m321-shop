package ch.bbw.shop.cart;

import java.util.UUID;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/cart")
public class CartController {

	private static final String CUSTOMER_ID = "X-Customer-Id";

	private final CartService cartService;

	public CartController(CartService cartService) {
		this.cartService = cartService;
	}

	@GetMapping
	public CartResponse getCart(@RequestHeader(CUSTOMER_ID) UUID customerId) {
		return CartResponse.from(cartService.getCart(customerId));
	}

	@PostMapping("/items")
	public CartResponse addItem(@RequestHeader(CUSTOMER_ID) UUID customerId,
			@Valid @RequestBody AddItemRequest request) {
		return CartResponse.from(cartService.addItem(customerId, request.productId(), request.quantity()));
	}

	@DeleteMapping("/items/{productId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void removeItem(@RequestHeader(CUSTOMER_ID) UUID customerId, @PathVariable String productId) {
		cartService.removeItem(customerId, productId);
	}

}
