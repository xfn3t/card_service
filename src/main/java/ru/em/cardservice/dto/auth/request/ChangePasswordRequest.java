package ru.em.cardservice.dto.auth.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ChangePasswordRequest {
	@NotBlank(message = "Password is required")
	@Size(min = 3, message = "Password must be at least 3 characters long")
	private String newPassword;
}