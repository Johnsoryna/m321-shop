package ch.bbw.shop.inventory;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StockService {

	private final StockRepository repository;

	public StockService(StockRepository repository) {
		this.repository = repository;
	}

	public Stock find(String productId) {
		return repository.findById(productId).orElseThrow(() -> new StockNotFoundException(productId));
	}

	// Legt den Bestand an, wenn es für das Produkt noch keinen gibt
	@Transactional
	public Stock setQuantity(String productId, int quantity) {
		Stock stock = repository.findById(productId).orElseGet(() -> new Stock(productId, quantity));
		stock.setQuantity(quantity);
		return repository.save(stock);
	}

}
