package ch.bbw.shop.catalog;

import java.util.List;

import org.springframework.stereotype.Service;

@Service
public class ProductService {

	private final ProductRepository repository;

	public ProductService(ProductRepository repository) {
		this.repository = repository;
	}

	public List<Product> findAll() {
		return repository.findAll();
	}

	public Product find(String id) {
		return repository.findById(id).orElseThrow(() -> new ProductNotFoundException(id));
	}

	public Product create(ProductRequest request) {
		// Ohne ID vergibt MongoDB selber eine
		return repository.save(new Product(null, request.name(), request.description(), request.price(),
				request.attributes()));
	}

	public Product update(String id, ProductRequest request) {
		Product product = find(id);
		product.update(request.name(), request.description(), request.price(), request.attributes());
		return repository.save(product);
	}

	public void delete(String id) {
		repository.delete(find(id));
	}

}
