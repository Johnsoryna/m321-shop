package ch.bbw.shop.catalog;

import java.net.URI;
import java.util.List;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Produkte")
@RestController
@RequestMapping("/products")
public class ProductController {

	private final ProductService productService;

	public ProductController(ProductService productService) {
		this.productService = productService;
	}

	@Operation(summary = "Alle Produkte")
	@GetMapping
	public List<ProductResponse> findAll() {
		return productService.findAll().stream().map(ProductResponse::from).toList();
	}

	@Operation(summary = "Ein Produkt")
	@GetMapping("/{id}")
	public ProductResponse find(@PathVariable String id) {
		return ProductResponse.from(productService.find(id));
	}

	// Anlegen, Ändern und Löschen dürfen nur Admins, das prüft das Gateway
	@Operation(summary = "Produkt anlegen (nur Admin)")
	@PostMapping
	public ResponseEntity<ProductResponse> create(@Valid @RequestBody ProductRequest request) {
		Product product = productService.create(request);
		return ResponseEntity.created(URI.create("/products/" + product.getId())).body(ProductResponse.from(product));
	}

	@Operation(summary = "Produkt ändern (nur Admin)")
	@PutMapping("/{id}")
	public ProductResponse update(@PathVariable String id, @Valid @RequestBody ProductRequest request) {
		return ProductResponse.from(productService.update(id, request));
	}

	@Operation(summary = "Produkt löschen (nur Admin)")
	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void delete(@PathVariable String id) {
		productService.delete(id);
	}

}
