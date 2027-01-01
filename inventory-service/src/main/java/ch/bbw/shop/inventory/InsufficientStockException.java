package ch.bbw.shop.inventory;

public class InsufficientStockException extends RuntimeException {

	public InsufficientStockException(String productId, int available, int wanted) {
		super("Von " + productId + " sind nur " + available + " an Lager, verlangt sind " + wanted);
	}

}
