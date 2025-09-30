package ru.em.cardservice.dto.card.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
@Builder
@AllArgsConstructor
public class CardResponse {
	private Long id;
	private String maskedPan;
	private String holderName;
	private LocalDate expiry;
	private String status;
	private BigDecimal balance;
}