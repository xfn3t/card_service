package ru.em.cardservice.entity.card;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import ru.em.cardservice.entity.BaseEntity;

@Entity
@Table(name = "card_statuses")
@Getter
@Setter
public class CardStatus extends BaseEntity {
	@Column(nullable = false, unique = true)
	private String name;
}