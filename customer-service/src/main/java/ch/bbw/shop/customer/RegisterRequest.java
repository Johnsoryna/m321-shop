package ch.bbw.shop.customer;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
		@NotBlank(message = "E-Mail fehlt") @Email(message = "E-Mail ist ungültig") @Size(max = 255, message = "E-Mail ist zu lang") String email,
		@NotNull(message = "Passwort fehlt") @Size(min = 8, max = 72, message = "Passwort muss 8 bis 72 Zeichen haben") String password,
		@NotBlank(message = "Name fehlt") @Size(max = 100, message = "Name ist zu lang") String name) {
}
