package ch.bbw.shop.cart;

import java.time.Duration;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Repository;

import tools.jackson.databind.json.JsonMapper;

@Repository
public class CartRepository {

	private static final Duration TTL = Duration.ofDays(7);

	private final StringRedisTemplate redis;
	private final JsonMapper jsonMapper;

	public CartRepository(StringRedisTemplate redis, JsonMapper jsonMapper) {
		this.redis = redis;
		this.jsonMapper = jsonMapper;
	}

	public Optional<Cart> findByCustomerId(UUID customerId) {
		String json = redis.opsForValue().get(key(customerId));
		return Optional.ofNullable(json).map(value -> jsonMapper.readValue(value, Cart.class));
	}

	public void save(Cart cart) {
		redis.opsForValue().set(key(cart.getCustomerId()), jsonMapper.writeValueAsString(cart), TTL);
	}

	private String key(UUID customerId) {
		return "cart:" + customerId;
	}

}
