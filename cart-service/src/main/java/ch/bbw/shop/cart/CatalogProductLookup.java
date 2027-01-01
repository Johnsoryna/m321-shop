package ch.bbw.shop.cart;

import java.util.Optional;

import feign.FeignException;

import org.springframework.cloud.client.circuitbreaker.CircuitBreaker;
import org.springframework.cloud.client.circuitbreaker.CircuitBreakerFactory;
import org.springframework.stereotype.Component;

@Component
public class CatalogProductLookup implements ProductLookup {

	private final CatalogClient catalogClient;
	private final CircuitBreaker circuitBreaker;

	public CatalogProductLookup(CatalogClient catalogClient, CircuitBreakerFactory<?, ?> circuitBreakerFactory) {
		this.catalogClient = catalogClient;
		this.circuitBreaker = circuitBreakerFactory.create("catalog");
	}

	@Override
	public Product find(String productId) {
		Optional<Product> product = circuitBreaker.run(() -> load(productId), this::fallback);
		return product.orElseThrow(ProductNotFoundException::new);
	}

	// 404 ist kein Ausfall, darum hier abfangen, damit es der Circuit Breaker nicht als Fehler zählt
	private Optional<Product> load(String productId) {
		try {
			return Optional.of(catalogClient.getProduct(productId));
		}
		catch (FeignException.NotFound e) {
			return Optional.empty();
		}
	}

	private Optional<Product> fallback(Throwable cause) {
		throw new CatalogUnavailableException(cause);
	}

}
