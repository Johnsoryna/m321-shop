package ch.bbw.shop.cart;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient("catalog-service")
public interface CatalogClient {

	@GetMapping("/products/{id}")
	Product getProduct(@PathVariable String id);

}
