package ru.em.cardservice.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import ru.em.cardservice.dto.transfer.request.TransferRequest;
import ru.em.cardservice.dto.transfer.response.TransferResponse;
import ru.em.cardservice.entity.card.Card;
import ru.em.cardservice.entity.card.CardStatus;
import ru.em.cardservice.entity.transfer.Transfer;
import ru.em.cardservice.entity.user.User;
import ru.em.cardservice.exception.InvalidOperationException;
import ru.em.cardservice.exception.NotFoundException;
import ru.em.cardservice.mapper.TransferMapper;
import ru.em.cardservice.repository.CardRepository;
import ru.em.cardservice.repository.TransferRepository;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransferServiceTest {

	@Mock
	private TransferRepository transferRepository;

	@Mock
	private CardRepository cardRepository;

	@Mock
	private TransferMapper transferMapper;

	@InjectMocks
	private TransferService transferService;

	private Card createTestCard(Long id, User owner, CardStatus status, BigDecimal balance) {
		Card card = new Card();
		card.setId(id);
		card.setOwner(owner);
		card.setStatus(status);
		card.setBalance(balance);
		card.setDeleted(false);
		return card;
	}

	private CardStatus createTestCardStatus(String name) {
		CardStatus status = new CardStatus();
		status.setName(name);
		return status;
	}

	private User createTestUser(Long id, String email) {
		User user = new User();
		user.setId(id);
		user.setEmail(email);
		return user;
	}

	@Test
	void transferBetweenOwnCardsShouldSuccess() {
		// Arrange
		Long userId = 1L;
		TransferRequest request = new TransferRequest();
		request.setFromCardId(1L);
		request.setToCardId(2L);
		request.setAmount(BigDecimal.valueOf(100.00));

		User owner = createTestUser(userId, "user@example.com");
		CardStatus activeStatus = createTestCardStatus("ACTIVE");

		Card fromCard = createTestCard(1L, owner, activeStatus, BigDecimal.valueOf(500.00));
		Card toCard = createTestCard(2L, owner, activeStatus, BigDecimal.valueOf(200.00));

		Transfer transfer = new Transfer();
		transfer.setId(1L);
		transfer.setFromCard(fromCard);
		transfer.setToCard(toCard);
		transfer.setAmount(BigDecimal.valueOf(100.00));
		transfer.setCreatedAt(Instant.now());

		TransferResponse expectedResponse = new TransferResponse(
				1L, 1L, 2L, BigDecimal.valueOf(100.00), Instant.now()
		);

		when(cardRepository.findByIdAndOwnerIdAndDeletedFalse(1L, userId))
				.thenReturn(Optional.of(fromCard));
		when(cardRepository.findByIdAndOwnerIdAndDeletedFalse(2L, userId))
				.thenReturn(Optional.of(toCard));
		when(transferRepository.save(any(Transfer.class))).thenReturn(transfer);
		when(transferMapper.toDto(transfer)).thenReturn(expectedResponse);

		// Act
		TransferResponse result = transferService.transfer(userId, request);

		// Assert
		assertNotNull(result);
		assertEquals(BigDecimal.valueOf(100.00), result.getAmount());
		assertEquals(1L, result.getFromCardId());
		assertEquals(2L, result.getToCardId());

		verify(cardRepository).save(fromCard);
		verify(cardRepository).save(toCard);
		verify(transferRepository).save(any(Transfer.class));

		// Verify balances were updated correctly
		assertEquals(BigDecimal.valueOf(400.00), fromCard.getBalance());
		assertEquals(BigDecimal.valueOf(300.00), toCard.getBalance());
	}

	@Test
	void transferToSameCardShouldThrowException() {
		// Arrange
		Long userId = 1L;
		TransferRequest request = new TransferRequest();
		request.setFromCardId(1L);
		request.setToCardId(1L);
		request.setAmount(BigDecimal.valueOf(100.00));

		// Act & Assert
		assertThrows(InvalidOperationException.class,
				() -> transferService.transfer(userId, request));

		verify(cardRepository, never()).save(any(Card.class));
		verify(transferRepository, never()).save(any(Transfer.class));
	}

	@Test
	void transferWithNonExistentFromCardShouldThrowException() {
		// Arrange
		Long userId = 1L;
		TransferRequest request = new TransferRequest();
		request.setFromCardId(999L);
		request.setToCardId(2L);
		request.setAmount(BigDecimal.valueOf(100.00));

		when(cardRepository.findByIdAndOwnerIdAndDeletedFalse(999L, userId))
				.thenReturn(Optional.empty());

		// Act & Assert
		assertThrows(NotFoundException.class,
				() -> transferService.transfer(userId, request));

		verify(cardRepository, never()).save(any(Card.class));
		verify(transferRepository, never()).save(any(Transfer.class));
	}

	@Test
	void transferWithNonExistentToCardShouldThrowException() {
		// Arrange
		Long userId = 1L;
		TransferRequest request = new TransferRequest();
		request.setFromCardId(1L);
		request.setToCardId(999L);
		request.setAmount(BigDecimal.valueOf(100.00));

		User owner = createTestUser(userId, "user@example.com");
		CardStatus activeStatus = createTestCardStatus("ACTIVE");
		Card fromCard = createTestCard(1L, owner, activeStatus, BigDecimal.valueOf(500.00));

		when(cardRepository.findByIdAndOwnerIdAndDeletedFalse(1L, userId))
				.thenReturn(Optional.of(fromCard));
		when(cardRepository.findByIdAndOwnerIdAndDeletedFalse(999L, userId))
				.thenReturn(Optional.empty());

		// Act & Assert
		assertThrows(NotFoundException.class,
				() -> transferService.transfer(userId, request));

		verify(cardRepository, never()).save(any(Card.class));
		verify(transferRepository, never()).save(any(Transfer.class));
	}

	@Test
	void transferBetweenDifferentUsersCardsShouldThrowException() {
		// Arrange
		Long userId = 1L;
		TransferRequest request = new TransferRequest();
		request.setFromCardId(1L);
		request.setToCardId(2L);
		request.setAmount(BigDecimal.valueOf(100.00));

		User owner1 = createTestUser(1L, "user1@example.com");
		User owner2 = createTestUser(2L, "user2@example.com");
		CardStatus activeStatus = createTestCardStatus("ACTIVE");

		Card fromCard = createTestCard(1L, owner1, activeStatus, BigDecimal.valueOf(500.00));
		Card toCard = createTestCard(2L, owner2, activeStatus, BigDecimal.valueOf(200.00));

		when(cardRepository.findByIdAndOwnerIdAndDeletedFalse(1L, userId))
				.thenReturn(Optional.of(fromCard));
		when(cardRepository.findByIdAndOwnerIdAndDeletedFalse(2L, userId))
				.thenReturn(Optional.of(toCard));

		// Act & Assert
		assertThrows(InvalidOperationException.class,
				() -> transferService.transfer(userId, request));

		verify(cardRepository, never()).save(any(Card.class));
		verify(transferRepository, never()).save(any(Transfer.class));
	}

	@Test
	void transferFromInactiveCardShouldThrowException() {
		// Arrange
		Long userId = 1L;
		TransferRequest request = new TransferRequest();
		request.setFromCardId(1L);
		request.setToCardId(2L);
		request.setAmount(BigDecimal.valueOf(100.00));

		User owner = createTestUser(userId, "user@example.com");
		CardStatus blockedStatus = createTestCardStatus("BLOCKED");
		CardStatus activeStatus = createTestCardStatus("ACTIVE");

		Card fromCard = createTestCard(1L, owner, blockedStatus, BigDecimal.valueOf(500.00));
		Card toCard = createTestCard(2L, owner, activeStatus, BigDecimal.valueOf(200.00));

		when(cardRepository.findByIdAndOwnerIdAndDeletedFalse(1L, userId))
				.thenReturn(Optional.of(fromCard));
		when(cardRepository.findByIdAndOwnerIdAndDeletedFalse(2L, userId))
				.thenReturn(Optional.of(toCard));

		// Act & Assert
		assertThrows(InvalidOperationException.class,
				() -> transferService.transfer(userId, request));

		verify(cardRepository, never()).save(any(Card.class));
		verify(transferRepository, never()).save(any(Transfer.class));
	}

	@Test
	void transferToInactiveCardShouldThrowException() {
		// Arrange
		Long userId = 1L;
		TransferRequest request = new TransferRequest();
		request.setFromCardId(1L);
		request.setToCardId(2L);
		request.setAmount(BigDecimal.valueOf(100.00));

		User owner = createTestUser(userId, "user@example.com");
		CardStatus activeStatus = createTestCardStatus("ACTIVE");
		CardStatus blockedStatus = createTestCardStatus("BLOCKED");

		Card fromCard = createTestCard(1L, owner, activeStatus, BigDecimal.valueOf(500.00));
		Card toCard = createTestCard(2L, owner, blockedStatus, BigDecimal.valueOf(200.00));

		when(cardRepository.findByIdAndOwnerIdAndDeletedFalse(1L, userId))
				.thenReturn(Optional.of(fromCard));
		when(cardRepository.findByIdAndOwnerIdAndDeletedFalse(2L, userId))
				.thenReturn(Optional.of(toCard));

		// Act & Assert
		assertThrows(InvalidOperationException.class,
				() -> transferService.transfer(userId, request));

		verify(cardRepository, never()).save(any(Card.class));
		verify(transferRepository, never()).save(any(Transfer.class));
	}

	@Test
	void transferWithInsufficientFundsShouldThrowException() {
		// Arrange
		Long userId = 1L;
		TransferRequest request = new TransferRequest();
		request.setFromCardId(1L);
		request.setToCardId(2L);
		request.setAmount(BigDecimal.valueOf(600.00));

		User owner = createTestUser(userId, "user@example.com");
		CardStatus activeStatus = createTestCardStatus("ACTIVE");

		Card fromCard = createTestCard(1L, owner, activeStatus, BigDecimal.valueOf(500.00));
		Card toCard = createTestCard(2L, owner, activeStatus, BigDecimal.valueOf(200.00));

		when(cardRepository.findByIdAndOwnerIdAndDeletedFalse(1L, userId))
				.thenReturn(Optional.of(fromCard));
		when(cardRepository.findByIdAndOwnerIdAndDeletedFalse(2L, userId))
				.thenReturn(Optional.of(toCard));

		// Act & Assert
		assertThrows(InvalidOperationException.class,
				() -> transferService.transfer(userId, request));

		verify(cardRepository, never()).save(any(Card.class));
		verify(transferRepository, never()).save(any(Transfer.class));
	}

	@Test
	void getUserTransfersShouldReturnPage() {
		// Arrange
		Long userId = 1L;
		Pageable pageable = PageRequest.of(0, 10);

		User owner = createTestUser(userId, "user@example.com");
		CardStatus activeStatus = createTestCardStatus("ACTIVE");

		Card card1 = createTestCard(1L, owner, activeStatus, BigDecimal.valueOf(500.00));
		Card card2 = createTestCard(2L, owner, activeStatus, BigDecimal.valueOf(200.00));

		Transfer transfer = new Transfer();
		transfer.setId(1L);
		transfer.setFromCard(card1);
		transfer.setToCard(card2);
		transfer.setAmount(BigDecimal.valueOf(100.00));
		transfer.setCreatedAt(Instant.now());

		TransferResponse transferResponse = new TransferResponse(
				1L, 1L, 2L, BigDecimal.valueOf(100.00), Instant.now()
		);

		when(cardRepository.findAllByOwnerIdAndDeletedFalse(eq(userId), any(Pageable.class)))
				.thenReturn(new PageImpl<>(List.of(card1, card2)));
		when(transferRepository.findByFromCardIdInOrToCardIdIn(
				anyList(), anyList(), eq(pageable)))
				.thenReturn(new PageImpl<>(List.of(transfer)));
		when(transferMapper.toDto(transfer)).thenReturn(transferResponse);

		// Act
		Page<TransferResponse> result = transferService.getUserTransfers(userId, pageable);

		// Assert
		assertNotNull(result);
		assertEquals(1, result.getTotalElements());
		verify(transferRepository).findByFromCardIdInOrToCardIdIn(anyList(), anyList(), eq(pageable));
	}

	@Test
	void getUserTransfersWithNoCardsShouldReturnEmptyPage() {
		// Arrange
		Long userId = 1L;
		Pageable pageable = PageRequest.of(0, 10);

		when(cardRepository.findAllByOwnerIdAndDeletedFalse(eq(userId), any(Pageable.class)))
				.thenReturn(new PageImpl<>(List.of()));

		// Act
		Page<TransferResponse> result = transferService.getUserTransfers(userId, pageable);

		// Assert
		assertNotNull(result);
		assertTrue(result.isEmpty());
		verify(transferRepository, never()).findByFromCardIdInOrToCardIdIn(anyList(), anyList(), any(Pageable.class));
	}

	@Test
	void transferWithZeroAmountShouldThrowException() {
		// Arrange
		Long userId = 1L;
		TransferRequest request = new TransferRequest();
		request.setFromCardId(1L);
		request.setToCardId(2L);
		request.setAmount(BigDecimal.ZERO);

		// Act & Assert
		assertThrows(InvalidOperationException.class,
				() -> transferService.transfer(userId, request));
	}

	@Test
	void transferWithNegativeAmountShouldThrowException() {
		// Arrange
		Long userId = 1L;
		TransferRequest request = new TransferRequest();
		request.setFromCardId(1L);
		request.setToCardId(2L);
		request.setAmount(BigDecimal.valueOf(-100.00));

		// Act & Assert
		assertThrows(InvalidOperationException.class,
				() -> transferService.transfer(userId, request));
	}

	@Test
	void transferWithExactBalanceShouldSuccess() {
		// Arrange
		Long userId = 1L;
		TransferRequest request = new TransferRequest();
		request.setFromCardId(1L);
		request.setToCardId(2L);
		request.setAmount(BigDecimal.valueOf(500.00));

		User owner = createTestUser(userId, "user@example.com");
		CardStatus activeStatus = createTestCardStatus("ACTIVE");

		Card fromCard = createTestCard(1L, owner, activeStatus, BigDecimal.valueOf(500.00));
		Card toCard = createTestCard(2L, owner, activeStatus, BigDecimal.valueOf(200.00));

		Transfer transfer = new Transfer();
		transfer.setId(1L);
		transfer.setFromCard(fromCard);
		transfer.setToCard(toCard);
		transfer.setAmount(BigDecimal.valueOf(500.00));

		TransferResponse expectedResponse = new TransferResponse(
				1L, 1L, 2L, BigDecimal.valueOf(500.00), Instant.now()
		);

		when(cardRepository.findByIdAndOwnerIdAndDeletedFalse(1L, userId))
				.thenReturn(Optional.of(fromCard));
		when(cardRepository.findByIdAndOwnerIdAndDeletedFalse(2L, userId))
				.thenReturn(Optional.of(toCard));
		when(transferRepository.save(any(Transfer.class))).thenReturn(transfer);
		when(transferMapper.toDto(transfer)).thenReturn(expectedResponse);

		// Act
		TransferResponse result = transferService.transfer(userId, request);

		// Assert
		assertNotNull(result);
		assertEquals(BigDecimal.ZERO, fromCard.getBalance());
		assertEquals(BigDecimal.valueOf(700.00), toCard.getBalance());
	}
}