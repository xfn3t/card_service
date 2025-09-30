package ru.em.cardservice.entity.card;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import ru.em.cardservice.entity.BaseEntity;
import ru.em.cardservice.entity.user.User;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "cards")
@Getter
@Setter
public class Card extends BaseEntity {
	@Column(name = "pan_encrypted", nullable = false)
	private byte[] panEncrypted;

	@Column(name = "pan_hash", nullable = false, length = 64)
	private String panHash;

	@ManyToOne
	@JoinColumn(name = "owner_id", nullable = false)
	private User owner;

	@Column(name = "holder_name")
	private String holderName;

	@Column(name = "expiry")
	private LocalDate expiry;

	@ManyToOne
	@JoinColumn(name = "status_id", nullable = false)
	private CardStatus status;

	@Column(name = "balance", precision = 19, scale = 2)
	@Setter(AccessLevel.NONE)
	private BigDecimal balance = BigDecimal.ZERO;

	public void setBalance(BigDecimal balance) {
		this.balance = balance != null ? balance : BigDecimal.ZERO;
	}

}