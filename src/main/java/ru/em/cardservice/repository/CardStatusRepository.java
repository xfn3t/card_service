package ru.em.cardservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.em.cardservice.entity.card.CardStatus;
import java.util.Optional;

public interface CardStatusRepository extends JpaRepository<CardStatus, Long> {
	Optional<CardStatus> findByName(String name);
}