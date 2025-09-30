package ru.em.cardservice.dto.transfer.response;

import lombok.AllArgsConstructor;
import lombok.Getter;
import java.math.BigDecimal;
import java.time.Instant;

@Getter
@AllArgsConstructor
public class TransferResponse {
	private Long id;
	private Long fromCardId;
	private Long toCardId;
	private BigDecimal amount;
	private Instant createdAt;
}