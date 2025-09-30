package ru.em.cardservice.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.em.cardservice.dto.transfer.request.TransferRequest;
import ru.em.cardservice.dto.transfer.response.TransferResponse;
import ru.em.cardservice.entity.card.Card;
import ru.em.cardservice.entity.transfer.Transfer;
import ru.em.cardservice.exception.InvalidOperationException;
import ru.em.cardservice.exception.NotFoundException;
import ru.em.cardservice.mapper.TransferMapper;
import ru.em.cardservice.repository.CardRepository;
import ru.em.cardservice.repository.TransferRepository;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TransferService {

	private final TransferRepository transferRepository;
	private final CardRepository cardRepository;
	private final TransferMapper transferMapper;

	@Transactional
	public TransferResponse transfer(Long userId, TransferRequest transferRequest) {
		if (transferRequest.getFromCardId().equals(transferRequest.getToCardId())) {
			throw new InvalidOperationException("Cannot transfer to the same card");
		}

		Card fromCard = cardRepository.findByIdAndOwnerIdAndDeletedFalse(
						transferRequest.getFromCardId(), userId)
				.orElseThrow(() -> new NotFoundException("Source card not found"));

		Card toCard = cardRepository.findByIdAndOwnerIdAndDeletedFalse(
						transferRequest.getToCardId(), userId)
				.orElseThrow(() -> new NotFoundException("Destination card not found"));

		if (!fromCard.getOwner().getId().equals(toCard.getOwner().getId())) {
			throw new InvalidOperationException("Transfer allowed only between own cards");
		}

		if (!"ACTIVE".equals(fromCard.getStatus().getName()) ||
				!"ACTIVE".equals(toCard.getStatus().getName())) {
			throw new InvalidOperationException("Card is not active");
		}

		if (fromCard.getBalance().compareTo(transferRequest.getAmount()) < 0) {
			throw new InvalidOperationException("Insufficient funds");
		}

		fromCard.setBalance(fromCard.getBalance().subtract(transferRequest.getAmount()));
		toCard.setBalance(toCard.getBalance().add(transferRequest.getAmount()));

		cardRepository.save(fromCard);
		cardRepository.save(toCard);

		Transfer transfer = new Transfer();
		transfer.setFromCard(fromCard);
		transfer.setToCard(toCard);
		transfer.setAmount(transferRequest.getAmount());

		Transfer savedTransfer = transferRepository.save(transfer);
		return transferMapper.toDto(savedTransfer);
	}

	@Transactional(readOnly = true)
	public Page<TransferResponse> getUserTransfers(Long userId, Pageable pageable) {
		List<Long> userCardIds = cardRepository.findAllByOwnerIdAndDeletedFalse(userId, Pageable.unpaged())
				.getContent()
				.stream()
				.map(Card::getId)
				.collect(Collectors.toList());

		if (userCardIds.isEmpty()) {
			return Page.empty(pageable);
		}

		return transferRepository.findByFromCardIdInOrToCardIdIn(userCardIds, userCardIds, pageable)
				.map(transferMapper::toDto);
	}
}
