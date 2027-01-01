package ch.bbw.shop.catalog;

public class ProductNotFoundException extends RuntimeException {

	public ProductNotFoundException(String id) {
		super("Produkt " + id + " gibt es nicht");
	}

}
