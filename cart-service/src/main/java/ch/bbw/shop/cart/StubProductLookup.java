package ch.bbw.shop.cart;

import java.math.BigDecimal;

import org.springframework.stereotype.Component;

// TODO: wird in #17 durch den Aufruf vom catalog-service ersetzt
@Component
public class StubProductLookup implements ProductLookup {

	@Override
	public Product find(String productId) {
		return new Product(productId, "Produkt " + productId, new BigDecimal("10.00"));
	}

}
