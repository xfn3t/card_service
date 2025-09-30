package ru.em.cardservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.query.Param;
import ru.em.cardservice.entity.card.Card;
import ru.em.cardservice.entity.card.CardStatus;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.math.BigDecimal;

public interface CardRepository extends JpaRepository<Card, Long>, JpaSpecificationExecutor<Card> {
	Page<Card> findAllByOwnerIdAndDeletedFalse(Long ownerId, Pageable pageable);
	Optional<Card> findByIdAndOwnerIdAndDeletedFalse(Long id, Long ownerId);
	Optional<Card> findByPanHash(String panHash);

	Page<Card> findAllByStatusName(String statusName, Pageable pageable);
	Page<Card> findAllByStatus(CardStatus status, Pageable pageable);

	@Modifying
	@Query(value = "UPDATE cards SET balance = balance - :amount WHERE id = :id AND balance >= :amount AND deleted = false", nativeQuery = true)
	int withdrawIfEnough(@Param("id") Long id, @Param("amount") BigDecimal amount);

	@Modifying
	@Query(value = "UPDATE cards SET balance = balance + :amount WHERE id = :id AND deleted = false", nativeQuery = true)
	int deposit(@Param("id") Long id, @Param("amount") BigDecimal amount);

	List<Card> findAllByExpiryBeforeAndStatusNot(LocalDate now, CardStatus expired);
}