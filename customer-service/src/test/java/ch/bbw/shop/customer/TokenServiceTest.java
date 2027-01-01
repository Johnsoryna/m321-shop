package ch.bbw.shop.customer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.util.UUID;

import javax.crypto.spec.SecretKeySpec;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

class TokenServiceTest {

	private static final String SECRET = "test-secret-nur-fuer-die-tests-1234567890";

	private final TokenService tokenService = new TokenService(SECRET);

	@Test
	void tokenContainsCustomerIdRoleAndExpiry() {
		UUID id = UUID.randomUUID();

		Jwt jwt = decode(tokenService.createToken(id, Role.ADMIN));

		assertThat(jwt.getSubject()).isEqualTo(id.toString());
		assertThat(jwt.getClaimAsStringList("roles")).containsExactly("ADMIN");
		assertThat(Duration.between(jwt.getIssuedAt(), jwt.getExpiresAt())).isEqualTo(Duration.ofHours(1));
	}

	@Test
	void shortSecretIsRejected() {
		assertThatThrownBy(() -> new TokenService("x".repeat(31)))
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("JWT_SECRET");
	}

	private Jwt decode(String token) {
		var key = new SecretKeySpec(SECRET.getBytes(), "HmacSHA256");
		return NimbusJwtDecoder.withSecretKey(key).build().decode(token);
	}

}
