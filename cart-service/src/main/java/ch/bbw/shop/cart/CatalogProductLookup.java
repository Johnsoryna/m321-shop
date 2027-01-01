package ch.bbw.shop.cart;

import feign.FeignException;

import org.springframework.stereotype.Component;

@Component
public class CatalogProductLookup implements ProductLookup {

	private final CatalogClient catalogClient;

	public CatalogProductLookup(CatalogClient catalogClient) {
		this.catalogClient = catalogClient;
	}

	@Override
	public Product find(String productId) {
		try {
			return catalogClient.getProduct(productId);
		}
		catch (FeignException.NotFound e) {
			throw new ProductNotFoundException();
		}
	}

}
