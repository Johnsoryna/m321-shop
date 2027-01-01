package ch.bbw.shop.catalog;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import org.springframework.data.mongodb.core.mapping.FieldType;

@Document("products")
public class Product {

	@Id
	private String id;

	private String name;

	private String description;

	// Als Decimal128 gespeichert, damit der Preis in MongoDB eine Zahl bleibt und kein Text wird
	@Field(targetType = FieldType.DECIMAL128)
	private BigDecimal price;

	// Freie Eigenschaften wie Grösse oder Speicher, je nach Produkt verschieden
	private Map<String, String> attributes = new HashMap<>();

	protected Product() {
	}

	public Product(String id, String name, String description, BigDecimal price, Map<String, String> attributes) {
		this.id = id;
		update(name, description, price, attributes);
	}

	public void update(String name, String description, BigDecimal price, Map<String, String> attributes) {
		this.name = name;
		this.description = description;
		this.price = price;
		this.attributes = attributes == null ? new HashMap<>() : new HashMap<>(attributes);
	}

	public String getId() {
		return id;
	}

	public String getName() {
		return name;
	}

	public String getDescription() {
		return description;
	}

	public BigDecimal getPrice() {
		return price;
	}

	public Map<String, String> getAttributes() {
		return attributes;
	}

}
