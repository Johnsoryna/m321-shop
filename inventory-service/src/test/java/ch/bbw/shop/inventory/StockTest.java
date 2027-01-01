package ch.bbw.shop.inventory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class StockTest {

	private final Stock stock = new Stock("p-1001", 10);

	@Test
	void reduceTakesQuantityFromStock() {
		stock.reduce(2);

		assertThat(stock.getQuantity()).isEqualTo(8);
	}

	@Test
	void wholeStockCanBeTaken() {
		stock.reduce(10);

		assertThat(stock.getQuantity()).isZero();
	}

	@Test
	void reduceFailsWhenStockIsNotEnough() {
		assertThatThrownBy(() -> stock.reduce(11))
				.isInstanceOf(InsufficientStockException.class)
				.hasMessage("Von p-1001 sind nur 10 an Lager, verlangt sind 11");
		assertThat(stock.getQuantity()).isEqualTo(10);
	}

	@ParameterizedTest
	@ValueSource(ints = { 0, -1 })
	void reduceNeedsPositiveQuantity(int quantity) {
		assertThatThrownBy(() -> stock.reduce(quantity)).isInstanceOf(IllegalArgumentException.class);
		assertThat(stock.getQuantity()).isEqualTo(10);
	}

	@Test
	void hasEnoughComparesWithStock() {
		assertThat(stock.hasEnough(10)).isTrue();
		assertThat(stock.hasEnough(11)).isFalse();
	}

	@Test
	void stockCanNotBeNegative() {
		assertThatThrownBy(() -> new Stock("p-1001", -1)).isInstanceOf(IllegalArgumentException.class);
		assertThatThrownBy(() -> stock.setQuantity(-1)).isInstanceOf(IllegalArgumentException.class);
		assertThat(stock.getQuantity()).isEqualTo(10);
	}

}
