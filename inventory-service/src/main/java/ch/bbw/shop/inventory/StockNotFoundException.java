package ch.bbw.shop.inventory;

public class StockNotFoundException extends RuntimeException {

	public StockNotFoundException(String productId) {
		super("Für " + productId + " gibt es keinen Bestand");
	}

}
