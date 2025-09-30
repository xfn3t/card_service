package ru.em.cardservice.dto.user.response;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
@AllArgsConstructor
public class AdminCardResponse {

	private Long id;
	private String panEncrypted;   // полный PAN в зашифрованном виде
	private String panHash;        // хэш PAN
	private String holderName;
	private LocalDate expiry;
	private String status;
	private BigDecimal balance;

	// инфо о владельце
	private Long ownerId;
	private String ownerEmail;
}
