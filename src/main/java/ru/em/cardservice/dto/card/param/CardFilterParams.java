package ru.em.cardservice.dto.card.param;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
public class CardFilterParams {

	@Schema(defaultValue = "ACTIVE")
	private String status;

	@Positive(message = "Owner ID must be positive")
	private Long ownerId;

	@DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
	private LocalDate expiryFrom;

	@DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
	private LocalDate expiryTo;

	@DecimalMin(value = "0", inclusive = false, message = "Minimum balance must be greater than 0")
	private BigDecimal minBalance;

	@Positive(message = "Maximum balance must be positive")
	private BigDecimal maxBalance;

	private Boolean deleted;
}