package ch.bbw.shop.customer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

class AuthServiceTest {

	private final CustomerRepository repository = mock();
	private final TokenService tokenService = mock();
	private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
	private final AuthService authService = new AuthService(repository, encoder, tokenService);

	@BeforeEach
	void setUp() {
		when(repository.save(any())).thenAnswer(call -> call.getArgument(0));
	}

	@Test
	void registerStoresPasswordAsBcryptHash() {
		Customer customer = authService.register("anna@shop.ch", "geheim123", "Anna");

		assertThat(customer.getPasswordHash()).startsWith("$2").isNotEqualTo("geheim123");
		assertThat(encoder.matches("geheim123", customer.getPasswordHash())).isTrue();
		assertThat(customer.getRole()).isEqualTo(Role.CUSTOMER);
	}

	@Test
	void registerIgnoresUpperCaseInEmail() {
		Customer customer = authService.register("Anna@Shop.ch", "geheim123", "Anna");

		assertThat(customer.getEmail()).isEqualTo("anna@shop.ch");
	}

	@Test
	void registerRejectsUsedEmail() {
		when(repository.existsByEmail("anna@shop.ch")).thenReturn(true);

		assertThatThrownBy(() -> authService.register("anna@shop.ch", "geheim123", "Anna"))
				.isInstanceOf(EmailAlreadyUsedException.class);
		verify(repository, never()).save(any());
	}

	@Test
	void sameEmailAtTheSameTimeIsRejected() {
		when(repository.existsByEmail("anna@shop.ch")).thenReturn(false, true);
		when(repository.save(any())).thenThrow(new DataIntegrityViolationException("doppelt"));

		assertThatThrownBy(() -> authService.register("anna@shop.ch", "geheim123", "Anna"))
				.isInstanceOf(EmailAlreadyUsedException.class);
	}

	@Test
	void otherDatabaseErrorIsNotReportedAsUsedEmail() {
		when(repository.save(any())).thenThrow(new DataIntegrityViolationException("etwas anderes"));

		assertThatThrownBy(() -> authService.register("anna@shop.ch", "geheim123", "Anna"))
				.isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	void loginReturnsToken() {
		var customer = new Customer("anna@shop.ch", encoder.encode("geheim123"), "Anna");
		when(repository.findByEmail("anna@shop.ch")).thenReturn(Optional.of(customer));
		when(tokenService.createToken(customer.getId(), Role.CUSTOMER)).thenReturn("token");

		assertThat(authService.login("anna@shop.ch", "geheim123")).isEqualTo("token");
	}

	@Test
	void loginRejectsWrongPassword() {
		var customer = new Customer("anna@shop.ch", encoder.encode("geheim123"), "Anna");
		when(repository.findByEmail("anna@shop.ch")).thenReturn(Optional.of(customer));

		assertThatThrownBy(() -> authService.login("anna@shop.ch", "falsch123"))
				.isInstanceOf(InvalidLoginException.class);
	}

	@Test
	void loginRejectsUnknownEmail() {
		assertThatThrownBy(() -> authService.login("niemand@shop.ch", "geheim123"))
				.isInstanceOf(InvalidLoginException.class);
	}

}
