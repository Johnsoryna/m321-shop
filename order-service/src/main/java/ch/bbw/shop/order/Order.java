package ch.bbw.shop.order;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;

@Entity
@Table(name = "orders")
public class Order {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	private UUID customerId;

	@Enumerated(EnumType.STRING)
	private OrderStatus status;

	private BigDecimal total;

	private Instant createdAt;

	@ElementCollection(fetch = FetchType.EAGER)
	@CollectionTable(name = "order_item", joinColumns = @JoinColumn(name = "order_id"))
	private List<OrderItem> items = new ArrayList<>();

	protected Order() {
	}

	public Order(UUID customerId, List<OrderItem> items) {
		this.customerId = customerId;
		this.items = new ArrayList<>(items);
		this.status = OrderStatus.PENDING;
		this.total = items.stream().map(OrderItem::subtotal).reduce(BigDecimal.ZERO, BigDecimal::add);
		this.createdAt = Instant.now();
	}

	public void confirm() {
		changeStatus(OrderStatus.CONFIRMED);
	}

	public void reject() {
		changeStatus(OrderStatus.REJECTED);
	}

	private void changeStatus(OrderStatus newStatus) {
		if (status != OrderStatus.PENDING) {
			throw new IllegalStateException("Bestellung ist schon " + status);
		}
		status = newStatus;
	}

	public UUID getId() {
		return id;
	}

	public UUID getCustomerId() {
		return customerId;
	}

	public OrderStatus getStatus() {
		return status;
	}

	public BigDecimal getTotal() {
		return total;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public List<OrderItem> getItems() {
		return items;
	}

}
