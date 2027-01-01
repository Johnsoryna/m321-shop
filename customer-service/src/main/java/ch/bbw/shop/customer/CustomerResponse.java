package ch.bbw.shop.customer;

import java.util.UUID;

public record CustomerResponse(UUID id, String email, String name) {

	static CustomerResponse from(Customer customer) {
		return new CustomerResponse(customer.getId(), customer.getEmail(), customer.getName());
	}

}
