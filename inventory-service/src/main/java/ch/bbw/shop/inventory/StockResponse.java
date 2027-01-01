package ch.bbw.shop.inventory;

public record StockResponse(String productId, int quantity) {

	static StockResponse from(Stock stock) {
		return new StockResponse(stock.getProductId(), stock.getQuantity());
	}

}
