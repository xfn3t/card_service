package ru.em.cardservice.repository.specification;

import org.springframework.data.jpa.domain.Specification;
import ru.em.cardservice.entity.card.Card;
import ru.em.cardservice.entity.card.CardStatus;

import jakarta.persistence.criteria.Join;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

public class CardSpecifications {

	public static Specification<Card> hasStatus(String status) {
		return (root, query, cb) -> {
			if (status == null) return null;

			Join<Card, CardStatus> statusJoin = root.join("status");
			return cb.equal(statusJoin.get("name"), status);
		};
	}

	public static Specification<Card> hasOwner(Long ownerId) {
		return (root, query, cb) -> ownerId == null ? null :
				cb.equal(root.get("owner").get("id"), ownerId);
	}

	public static Specification<Card> expiryBetween(LocalDate from, LocalDate to) {
		return (root, query, cb) -> {
			if (from == null && to == null) return null;
			if (from != null && to != null) return cb.between(root.get("expiry"), from, to);
			if (from != null) return cb.greaterThanOrEqualTo(root.get("expiry"), from);
			return cb.lessThanOrEqualTo(root.get("expiry"), to);
		};
	}

	public static Specification<Card> balanceBetween(BigDecimal min, BigDecimal max) {
		return (root, query, cb) -> {
			if (min == null && max == null) return null;
			if (min != null && max != null) return cb.between(root.get("balance"), min, max);
			if (min != null) return cb.greaterThanOrEqualTo(root.get("balance"), min);
			return cb.lessThanOrEqualTo(root.get("balance"), max);
		};
	}

	public static Specification<Card> deleted(Boolean deleted) {
		return (root, query, cb) -> cb.equal(root.get("deleted"), deleted != null && deleted);
	}
}