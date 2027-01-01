package ch.bbw.shop.customer;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

	// BCrypt kann höchstens 72 Bytes, Umlaute brauchen 2
	private static final int MAX_PASSWORD_BYTES = 72;

	private final CustomerRepository repository;
	private final PasswordEncoder passwordEncoder;
	private final TokenService tokenService;

	public AuthService(CustomerRepository repository, PasswordEncoder passwordEncoder, TokenService tokenService) {
		this.repository = repository;
		this.passwordEncoder = passwordEncoder;
		this.tokenService = tokenService;
	}

	public Customer register(String email, String password, String name) {
		if (password.getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES) {
			throw new PasswordTooLongException();
		}
		String normalizedEmail = normalize(email);
		if (repository.existsByEmail(normalizedEmail)) {
			throw new EmailAlreadyUsedException();
		}
		try {
			return repository.save(new Customer(normalizedEmail, passwordEncoder.encode(password), name));
		}
		catch (DataIntegrityViolationException e) {
			// Kommt, wenn sich zwei gleichzeitig mit der gleichen E-Mail registrieren
			if (repository.existsByEmail(normalizedEmail)) {
				throw new EmailAlreadyUsedException();
			}
			throw e;
		}
	}

	public String login(String email, String password) {
		Customer customer = repository.findByEmail(normalize(email))
				.filter(c -> passwordEncoder.matches(password, c.getPasswordHash()))
				.orElseThrow(InvalidLoginException::new);
		return tokenService.createToken(customer.getId(), customer.getRole());
	}

	private String normalize(String email) {
		return email.toLowerCase(Locale.ROOT);
	}

}
