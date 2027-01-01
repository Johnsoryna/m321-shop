package ch.bbw.shop.inventory;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Lagerbestand")
@RestController
@RequestMapping("/inventory")
public class StockController {

	private final StockService stockService;

	public StockController(StockService stockService) {
		this.stockService = stockService;
	}

	@Operation(summary = "Bestand von einem Produkt")
	@GetMapping("/{productId}")
	public StockResponse find(@PathVariable String productId) {
		return StockResponse.from(stockService.find(productId));
	}

	// Den Bestand setzen dürfen nur Admins, das prüft das Gateway
	@Operation(summary = "Bestand setzen (nur Admin)")
	@PutMapping("/{productId}")
	public StockResponse setQuantity(
			@PathVariable @Size(max = 100, message = "Produkt-ID ist zu lang") String productId,
			@Valid @RequestBody StockRequest request) {
		return StockResponse.from(stockService.setQuantity(productId, request.quantity()));
	}

}
