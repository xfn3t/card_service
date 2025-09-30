package ru.em.cardservice.dto.card.request;

import jakarta.validation.constraints.Size;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class CardUpdateRequest {
	@Size(max = 100, message = "Holder name must not exceed 100 characters")
	private String holderName;

	private LocalDate expiry;

	private BigDecimal balance;

	private Long ownerId;

	private Long statusId;
}