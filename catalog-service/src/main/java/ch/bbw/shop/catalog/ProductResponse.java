package ch.bbw.shop.catalog;

import java.math.BigDecimal;
import java.util.Map;

public record ProductResponse(String id, String name, String description, BigDecimal price,
		Map<String, String> attributes) {

	static ProductResponse from(Product product) {
		return new ProductResponse(product.getId(), product.getName(), product.getDescription(), product.getPrice(),
				product.getAttributes());
	}

}
