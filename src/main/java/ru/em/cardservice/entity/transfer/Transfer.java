package ru.em.cardservice.entity.transfer;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import ru.em.cardservice.entity.BaseEntity;
import ru.em.cardservice.entity.card.Card;

import java.math.BigDecimal;

@Entity
@Table(name = "transfers")
@Getter
@Setter
public class Transfer extends BaseEntity {
	@ManyToOne
	@JoinColumn(name = "from_card_id", nullable = false)
	private Card fromCard;

	@ManyToOne
	@JoinColumn(name = "to_card_id", nullable = false)
	private Card toCard;

	@Column(name = "amount", precision = 19, scale = 2)
	private BigDecimal amount;
}