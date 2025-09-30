package ru.em.cardservice.dto.card.request;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
public class CardCreateRequest {

	@Size(min = 16, max = 19, message = "PAN must be between 16 and 19 digits")
	private String pan;

	@NotBlank(message = "Holder name is required")
	private String holderName;

	@Future(message = "Expiry date must be in the future")
	private LocalDate expiry;

	@DecimalMin(value = "0.0", inclusive = false, message = "Balance must be greater than 0")
	private BigDecimal balance;

	@NotNull(message = "Owner ID is required")
	private Long ownerId;

	private Long statusId;
}
