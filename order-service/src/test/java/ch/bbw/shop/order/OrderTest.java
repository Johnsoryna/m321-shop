package ch.bbw.shop.order;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

class OrderTest {

	private final Order order = new Order(UUID.randomUUID(), List.of(
			new OrderItem("p1", "T-Shirt", new BigDecimal("19.90"), 2),
			new OrderItem("p2", "Mütze", new BigDecimal("12.50"), 1)));

	@Test
	void totalIsSumOfAllItems() {
		assertThat(order.getTotal()).isEqualByComparingTo("52.30");
	}

	@Test
	void newOrderIsPending() {
		assertThat(order.getStatus()).isEqualTo(OrderStatus.PENDING);
	}

	@Test
	void pendingOrderCanBeConfirmed() {
		order.confirm();

		assertThat(order.getStatus()).isEqualTo(OrderStatus.CONFIRMED);
	}

	@Test
	void pendingOrderCanBeRejected() {
		order.reject();

		assertThat(order.getStatus()).isEqualTo(OrderStatus.REJECTED);
	}

	@Test
	void confirmedOrderCannotBeRejected() {
		order.confirm();

		assertThatThrownBy(order::reject).isInstanceOf(IllegalStateException.class);
		assertThat(order.getStatus()).isEqualTo(OrderStatus.CONFIRMED);
	}

	@Test
	void rejectedOrderCannotBeConfirmed() {
		order.reject();

		assertThatThrownBy(order::confirm).isInstanceOf(IllegalStateException.class);
		assertThat(order.getStatus()).isEqualTo(OrderStatus.REJECTED);
	}

}
