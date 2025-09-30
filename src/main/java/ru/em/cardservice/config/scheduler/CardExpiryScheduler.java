package ru.em.cardservice.config.scheduler;

import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import ru.em.cardservice.entity.card.Card;
import ru.em.cardservice.entity.card.CardStatus;
import ru.em.cardservice.repository.CardRepository;
import ru.em.cardservice.repository.CardStatusRepository;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CardExpiryScheduler {

	private final CardRepository cardRepository;
	private final CardStatusRepository cardStatusRepository;

	@Scheduled(cron = "0 0 0 * * *")
	public void markExpiredCards() {
		CardStatus expiredStatus = cardStatusRepository.findByName("EXPIRED")
				.orElseThrow(() -> new IllegalStateException("CardStatus 'EXPIRED' not found"));

		List<Card> expiredCards = cardRepository.findAllByExpiryBeforeAndStatusNot(
				LocalDate.now(),
				expiredStatus
		);

		expiredCards.forEach(card -> card.setStatus(expiredStatus));
		cardRepository.saveAll(expiredCards);
	}
}

