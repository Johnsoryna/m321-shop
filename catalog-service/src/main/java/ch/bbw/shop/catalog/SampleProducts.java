package ch.bbw.shop.catalog;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

// Legt beim ersten Start ein paar Produkte an, damit der Shop nicht leer ist.
// Die IDs sind fest, weil der inventory-service für genau diese IDs einen Startbestand hat.
@Component
public class SampleProducts implements ApplicationRunner {

	private final ProductRepository repository;

	public SampleProducts(ProductRepository repository) {
		this.repository = repository;
	}

	@Override
	public void run(ApplicationArguments args) {
		if (repository.count() > 0) {
			return;
		}
		repository.saveAll(List.of(
				new Product("p-1001", "T-Shirt", "Aus Baumwolle, weiss", new BigDecimal("19.90"),
						Map.of("Grösse", "M")),
				new Product("p-1002", "Kapuzenpullover", "Mit Reissverschluss, grau", new BigDecimal("59.00"),
						Map.of("Grösse", "L")),
				new Product("p-1003", "Kopfhörer", "Kabellos, mit Ladehülle", new BigDecimal("129.50"),
						Map.of("Farbe", "Schwarz")),
				new Product("p-1004", "Handy", "6.1 Zoll Bildschirm", new BigDecimal("699.00"),
						Map.of("Speicher", "128 GB", "Farbe", "Blau"))));
	}

}
