package ch.bbw.shop.cart;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class CartTest {

	private static final Product SHIRT = new Product("p1", "T-Shirt", new BigDecimal("19.90"));
	private static final Product CAP = new Product("p2", "Mütze", new BigDecimal("12.50"));

	private final Cart cart = new Cart(UUID.randomUUID());

	@Test
	void emptyCartHasTotalZero() {
		assertThat(cart.total()).isEqualByComparingTo("0");
	}

	@Test
	void totalIsSumOfAllItems() {
		cart.add(SHIRT, 2);
		cart.add(CAP, 1);

		assertThat(cart.total()).isEqualByComparingTo("52.30");
	}

	@Test
	void sameProductIncreasesQuantity() {
		cart.add(SHIRT, 2);
		cart.add(SHIRT, 3);

		assertThat(cart.getItems()).hasSize(1);
		assertThat(cart.getItems().getFirst().quantity()).isEqualTo(5);
	}

	@Test
	void removeDeletesOnlyThisProduct() {
		cart.add(SHIRT, 2);
		cart.add(CAP, 1);

		assertThat(cart.remove("p1")).isTrue();

		assertThat(cart.getItems()).extracting(CartItem::productId).containsExactly("p2");
	}

	@Test
	void removeUnknownProductReturnsFalse() {
		cart.add(SHIRT, 2);

		assertThat(cart.remove("p9")).isFalse();
		assertThat(cart.getItems()).hasSize(1);
	}

	@Test
	void quantityPerProductIsLimited() {
		cart.add(SHIRT, 600);
		cart.add(SHIRT, 400);

		assertThatThrownBy(() -> cart.add(SHIRT, 1)).isInstanceOf(InvalidQuantityException.class);
		assertThat(cart.getItems().getFirst().quantity()).isEqualTo(1000);
	}

	@ParameterizedTest
	@ValueSource(ints = { 0, -1 })
	void quantityMustBePositive(int quantity) {
		assertThatThrownBy(() -> cart.add(SHIRT, quantity)).isInstanceOf(InvalidQuantityException.class);
		assertThat(cart.getItems()).isEmpty();
	}

}
