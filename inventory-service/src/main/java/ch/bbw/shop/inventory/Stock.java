package ch.bbw.shop.inventory;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

@Entity
public class Stock {

	@Id
	private String productId;

	private int quantity;

	protected Stock() {
	}

	public Stock(String productId, int quantity) {
		this.productId = productId;
		setQuantity(quantity);
	}

	public boolean hasEnough(int wanted) {
		return wanted <= quantity;
	}

	public void reduce(int wanted) {
		if (wanted < 1) {
			throw new IllegalArgumentException("Menge muss mindestens 1 sein");
		}
		if (!hasEnough(wanted)) {
			throw new InsufficientStockException(productId, quantity, wanted);
		}
		quantity -= wanted;
	}

	public void setQuantity(int quantity) {
		if (quantity < 0) {
			throw new IllegalArgumentException("Bestand darf nicht negativ sein");
		}
		this.quantity = quantity;
	}

	public String getProductId() {
		return productId;
	}

	public int getQuantity() {
		return quantity;
	}

}
