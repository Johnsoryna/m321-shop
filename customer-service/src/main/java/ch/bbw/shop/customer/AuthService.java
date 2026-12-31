package ch.bbw.shop.customer;

import java.util.Locale;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

	private final CustomerRepository repository;
	private final PasswordEncoder passwordEncoder;
	private final TokenService tokenService;

	public AuthService(CustomerRepository repository, PasswordEncoder passwordEncoder, TokenService tokenService) {
		this.repository = repository;
		this.passwordEncoder = passwordEncoder;
		this.tokenService = tokenService;
	}

	public Customer register(String email, String password, String name) {
		String normalizedEmail = normalize(email);
		if (repository.existsByEmail(normalizedEmail)) {
			throw new EmailAlreadyUsedException();
		}
		return repository.save(new Customer(normalizedEmail, passwordEncoder.encode(password), name));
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
