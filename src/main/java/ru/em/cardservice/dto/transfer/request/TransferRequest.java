package ru.em.cardservice.dto.transfer.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;

@Getter
@Setter
public class TransferRequest {
	@NotNull(message = "Source card is required")
	private Long fromCardId;

	@NotNull(message = "Destination card is required")
	private Long toCardId;

	@NotNull(message = "Amount is required")
	@DecimalMin(value = "0.01", message = "Amount must be greater than 0")
	private BigDecimal amount;
}