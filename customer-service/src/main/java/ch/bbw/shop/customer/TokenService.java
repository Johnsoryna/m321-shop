package ch.bbw.shop.customer;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import javax.crypto.spec.SecretKeySpec;

import com.nimbusds.jose.jwk.source.ImmutableSecret;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.stereotype.Service;

@Service
public class TokenService {

	public static final Duration VALIDITY = Duration.ofHours(1);

	private final JwtEncoder encoder;

	public TokenService(@Value("${jwt.secret}") String secret) {
		byte[] bytes = secret.getBytes(StandardCharsets.UTF_8);
		if (bytes.length < 32) {
			throw new IllegalStateException("JWT_SECRET ist zu kurz, es braucht mindestens 32 Zeichen");
		}
		var key = new SecretKeySpec(bytes, "HmacSHA256");
		this.encoder = new NimbusJwtEncoder(new ImmutableSecret<>(key));
	}

	public String createToken(UUID customerId, Role role) {
		Instant now = Instant.now();
		var header = JwsHeader.with(MacAlgorithm.HS256).build();
		var claims = JwtClaimsSet.builder()
				.subject(customerId.toString())
				.claim("roles", List.of(role.name()))
				.issuedAt(now)
				.expiresAt(now.plus(VALIDITY))
				.build();
		return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
	}

}
