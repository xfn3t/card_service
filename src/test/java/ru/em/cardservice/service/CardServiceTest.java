package ru.em.cardservice.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import ru.em.cardservice.dto.card.request.CardCreateRequest;
import ru.em.cardservice.dto.card.request.CardUpdateRequest;
import ru.em.cardservice.dto.card.param.CardFilterParams;
import ru.em.cardservice.dto.global.param.PaginationRequest;
import ru.em.cardservice.dto.user.response.AdminCardResponse;
import ru.em.cardservice.dto.card.response.CardResponse;
import ru.em.cardservice.dto.card.response.CardStatusResponse;
import ru.em.cardservice.entity.card.Card;
import ru.em.cardservice.entity.card.CardStatus;
import ru.em.cardservice.entity.user.User;
import ru.em.cardservice.exception.AlreadyExistsException;
import ru.em.cardservice.exception.InvalidOperationException;
import ru.em.cardservice.exception.NotFoundException;
import ru.em.cardservice.mapper.CardMapper;
import ru.em.cardservice.mapper.CardStatusMapper;
import ru.em.cardservice.repository.CardRepository;
import ru.em.cardservice.repository.CardStatusRepository;
import ru.em.cardservice.util.PanCryptoService;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CardServiceTest {

	@Mock
	private CardRepository cardRepository;

	@Mock
	private UserService userService;

	@Mock
	private CardStatusRepository cardStatusRepository;

	@Mock
	private PanCryptoService panCryptoService;

	@Mock
	private CardMapper cardMapper;

	@Mock
	private CardStatusMapper cardStatusMapper;

	@InjectMocks
	private CardService cardService;

	private Card createTestCard(Long id, User owner, CardStatus status, BigDecimal balance) {
		Card card = new Card();
		card.setId(id);
		card.setPanEncrypted("encrypted-pan".getBytes());
		card.setPanHash("pan-hash");
		card.setOwner(owner);
		card.setHolderName("Test Holder");
		card.setExpiry(LocalDate.now().plusYears(1));
		card.setStatus(status);
		card.setBalance(balance);
		card.setDeleted(false);
		return card;
	}

	private CardStatus createTestCardStatus(Long id, String name) {
		CardStatus status = new CardStatus();
		status.setId(id);
		status.setName(name);
		status.setDeleted(false);
		return status;
	}

	private User createTestUser(Long id, String email) {
		User user = new User();
		user.setId(id);
		user.setEmail(email);
		user.setDeleted(false);
		return user;
	}

	@Test
	void createCardWithGeneratedPanNumberShouldSuccess() {
		CardCreateRequest request = new CardCreateRequest();
		request.setHolderName("John Doe");
		request.setExpiry(LocalDate.of(2026, 12, 31));
		request.setBalance(BigDecimal.valueOf(1500.50));
		request.setOwnerId(1L);

		String generatedPan = "4111111111111111";
		String panHash = "a1b2c3d4e5f6g7h8";
		byte[] encryptedPan = "encryptedPanData123".getBytes();

		CardStatus activeStatus = createTestCardStatus(1L, "ACTIVE");
		User owner = createTestUser(1L, "owner@example.com");

		Card savedCard = createTestCard(1L, owner, activeStatus, BigDecimal.valueOf(1500.50));

		CardResponse expectedResponse = CardResponse.builder()
				.id(1L)
				.maskedPan("************1111")
				.holderName("John Doe")
				.expiry(LocalDate.of(2026, 12, 31))
				.status("ACTIVE")
				.balance(BigDecimal.valueOf(1500.50))
				.build();

		when(panCryptoService.generateValidCardNumber()).thenReturn(generatedPan);
		when(panCryptoService.isValidLuhn(generatedPan)).thenReturn(true);
		when(panCryptoService.hashPan(generatedPan)).thenReturn(panHash);
		when(panCryptoService.encrypt(generatedPan)).thenReturn(encryptedPan);
		when(cardRepository.findByPanHash(panHash)).thenReturn(Optional.empty());
		when(userService.findEntityById(1L)).thenReturn(owner);
		when(cardStatusRepository.findByName("ACTIVE")).thenReturn(Optional.of(activeStatus));
		when(cardRepository.save(any(Card.class))).thenReturn(savedCard);
		when(cardMapper.toDtoWithMaskedPan(any(Card.class), eq(panCryptoService))).thenReturn(expectedResponse);

		CardResponse result = cardService.create(request);

		assertNotNull(result);
		assertEquals(expectedResponse, result);
		verify(cardRepository).save(any(Card.class));
		verify(panCryptoService).generateValidCardNumber();
	}

	@Test
	void createCardWithCustomPanNumberShouldSuccess() {
		CardCreateRequest request = new CardCreateRequest();
		request.setPan("5555555555554444");
		request.setHolderName("Jane Smith");
		request.setExpiry(LocalDate.of(2027, 6, 30));
		request.setBalance(BigDecimal.valueOf(5000.00));
		request.setOwnerId(2L);

		String panHash = "h8g7f6e5d4c3b2a1";
		byte[] encryptedPan = "encryptedCustomPan456".getBytes();

		CardStatus activeStatus = createTestCardStatus(1L, "ACTIVE");
		User owner = createTestUser(2L, "jane@example.com");

		Card savedCard = createTestCard(2L, owner, activeStatus, BigDecimal.valueOf(5000.00));

		CardResponse expectedResponse = CardResponse.builder()
				.id(2L)
				.maskedPan("************4444")
				.holderName("Jane Smith")
				.expiry(LocalDate.of(2027, 6, 30))
				.status("ACTIVE")
				.balance(BigDecimal.valueOf(5000.00))
				.build();

		when(panCryptoService.isValidLuhn("5555555555554444")).thenReturn(true);
		when(panCryptoService.hashPan("5555555555554444")).thenReturn(panHash);
		when(panCryptoService.encrypt("5555555555554444")).thenReturn(encryptedPan);
		when(cardRepository.findByPanHash(panHash)).thenReturn(Optional.empty());
		when(userService.findEntityById(2L)).thenReturn(owner);
		when(cardStatusRepository.findByName("ACTIVE")).thenReturn(Optional.of(activeStatus));
		when(cardRepository.save(any(Card.class))).thenReturn(savedCard);
		when(cardMapper.toDtoWithMaskedPan(any(Card.class), eq(panCryptoService))).thenReturn(expectedResponse);

		CardResponse result = cardService.create(request);

		assertNotNull(result);
		assertEquals(expectedResponse, result);
		verify(cardRepository).save(any(Card.class));
	}

	@Test
	void createCardWithInvalidPanShouldThrowInvalidOperationException() {
		CardCreateRequest request = new CardCreateRequest();
		request.setPan("1234567890123456");
		request.setHolderName("Invalid User");
		request.setExpiry(LocalDate.now().plusYears(2));
		request.setBalance(BigDecimal.valueOf(1000));
		request.setOwnerId(1L);

		when(panCryptoService.isValidLuhn("1234567890123456")).thenReturn(false);

		assertThrows(InvalidOperationException.class, () -> cardService.create(request));
		verify(cardRepository, never()).save(any(Card.class));
	}

	@Test
	void createCardWithExistingPanShouldThrowAlreadyExistsException() {
		CardCreateRequest request = new CardCreateRequest();
		request.setPan("4111111111111111");
		request.setHolderName("Duplicate User");
		request.setExpiry(LocalDate.now().plusYears(2));
		request.setBalance(BigDecimal.valueOf(1000));
		request.setOwnerId(1L);

		String panHash = "existingPanHash";
		Card existingCard = new Card();

		when(panCryptoService.isValidLuhn("4111111111111111")).thenReturn(true);
		when(panCryptoService.hashPan("4111111111111111")).thenReturn(panHash);
		when(cardRepository.findByPanHash(panHash)).thenReturn(Optional.of(existingCard));

		assertThrows(AlreadyExistsException.class, () -> cardService.create(request));
		verify(cardRepository, never()).save(any(Card.class));
	}

	@Test
	void createCardWithNullBalanceShouldSetZeroBalance() {
		CardCreateRequest request = new CardCreateRequest();
		request.setHolderName("John Doe");
		request.setExpiry(LocalDate.of(2026, 12, 31));
		request.setBalance(null);
		request.setOwnerId(1L);

		String generatedPan = "4111111111111111";
		String panHash = "a1b2c3d4e5f6g7h8";
		byte[] encryptedPan = "encryptedPanData123".getBytes();

		CardStatus activeStatus = createTestCardStatus(1L, "ACTIVE");
		User owner = createTestUser(1L, "owner@example.com");

		Card savedCard = createTestCard(1L, owner, activeStatus, BigDecimal.ZERO);

		CardResponse expectedResponse = CardResponse.builder()
				.id(1L)
				.maskedPan("************1111")
				.holderName("John Doe")
				.expiry(LocalDate.of(2026, 12, 31))
				.status("ACTIVE")
				.balance(BigDecimal.ZERO)
				.build();

		when(panCryptoService.generateValidCardNumber()).thenReturn(generatedPan);
		when(panCryptoService.isValidLuhn(generatedPan)).thenReturn(true);
		when(panCryptoService.hashPan(generatedPan)).thenReturn(panHash);
		when(panCryptoService.encrypt(generatedPan)).thenReturn(encryptedPan);
		when(cardRepository.findByPanHash(panHash)).thenReturn(Optional.empty());
		when(userService.findEntityById(1L)).thenReturn(owner);
		when(cardStatusRepository.findByName("ACTIVE")).thenReturn(Optional.of(activeStatus));
		when(cardRepository.save(any(Card.class))).thenReturn(savedCard);
		when(cardMapper.toDtoWithMaskedPan(any(Card.class), eq(panCryptoService))).thenReturn(expectedResponse);

		CardResponse result = cardService.create(request);

		assertNotNull(result);
		assertEquals(BigDecimal.ZERO, result.getBalance());
	}

	@Test
	void createCardWithStatusIdShouldUseProvidedStatus() {
		CardCreateRequest request = new CardCreateRequest();
		request.setHolderName("John Doe");
		request.setExpiry(LocalDate.of(2026, 12, 31));
		request.setBalance(BigDecimal.valueOf(1000));
		request.setOwnerId(1L);
		request.setStatusId(2L);

		String generatedPan = "4111111111111111";
		String panHash = "a1b2c3d4e5f6g7h8";
		byte[] encryptedPan = "encryptedPanData123".getBytes();

		CardStatus blockedStatus = createTestCardStatus(2L, "BLOCKED");
		User owner = createTestUser(1L, "owner@example.com");

		Card savedCard = createTestCard(1L, owner, blockedStatus, BigDecimal.valueOf(1000));

		CardResponse expectedResponse = CardResponse.builder()
				.id(1L)
				.maskedPan("************1111")
				.holderName("John Doe")
				.status("BLOCKED")
				.balance(BigDecimal.valueOf(1000))
				.build();

		when(panCryptoService.generateValidCardNumber()).thenReturn(generatedPan);
		when(panCryptoService.isValidLuhn(generatedPan)).thenReturn(true);
		when(panCryptoService.hashPan(generatedPan)).thenReturn(panHash);
		when(panCryptoService.encrypt(generatedPan)).thenReturn(encryptedPan);
		when(cardRepository.findByPanHash(panHash)).thenReturn(Optional.empty());
		when(userService.findEntityById(1L)).thenReturn(owner);
		when(cardStatusRepository.findById(2L)).thenReturn(Optional.of(blockedStatus));
		when(cardRepository.save(any(Card.class))).thenReturn(savedCard);
		when(cardMapper.toDtoWithMaskedPan(any(Card.class), eq(panCryptoService))).thenReturn(expectedResponse);

		CardResponse result = cardService.create(request);

		assertNotNull(result);
		assertEquals("BLOCKED", result.getStatus());
		verify(cardStatusRepository).findById(2L);
		verify(cardStatusRepository, never()).findByName("ACTIVE");
	}

	@Test
	void updateCardWithAllFieldsShouldSuccess() {
		Long cardId = 1L;
		CardUpdateRequest request = new CardUpdateRequest();
		request.setHolderName("Updated Name");
		request.setExpiry(LocalDate.of(2028, 12, 31));
		request.setBalance(BigDecimal.valueOf(3000.75));
		request.setOwnerId(3L);
		request.setStatusId(2L);

		User originalOwner = createTestUser(1L, "original@example.com");
		CardStatus originalStatus = createTestCardStatus(1L, "ACTIVE");
		Card existingCard = createTestCard(cardId, originalOwner, originalStatus, BigDecimal.valueOf(1500.00));

		User newOwner = createTestUser(3L, "newowner@example.com");
		CardStatus blockedStatus = createTestCardStatus(2L, "BLOCKED");

		AdminCardResponse expectedResponse = new AdminCardResponse(
				cardId, "encryptedPan123", "panHash456", "Updated Name",
				LocalDate.of(2028, 12, 31), "BLOCKED", BigDecimal.valueOf(3000.75),
				3L, "newowner@example.com"
		);

		when(cardRepository.findById(cardId)).thenReturn(Optional.of(existingCard));
		when(userService.findEntityById(3L)).thenReturn(newOwner);
		when(cardStatusRepository.findById(2L)).thenReturn(Optional.of(blockedStatus));
		when(cardRepository.save(existingCard)).thenReturn(existingCard);
		when(cardMapper.toAdminDtoWithMaskedPan(existingCard, panCryptoService)).thenReturn(expectedResponse);

		AdminCardResponse result = cardService.update(cardId, request);

		assertNotNull(result);
		assertEquals(expectedResponse, result);
		assertEquals("Updated Name", existingCard.getHolderName());
		assertEquals(LocalDate.of(2028, 12, 31), existingCard.getExpiry());
		assertEquals(BigDecimal.valueOf(3000.75), existingCard.getBalance());
		assertEquals(newOwner, existingCard.getOwner());
		assertEquals(blockedStatus, existingCard.getStatus());
	}

	@Test
	void updateCardWithPartialFieldsShouldSuccess() {
		Long cardId = 1L;
		CardUpdateRequest request = new CardUpdateRequest();
		request.setHolderName("Only Name Updated");
		request.setBalance(BigDecimal.valueOf(2000.00));

		User originalOwner = createTestUser(1L, "original@example.com");
		CardStatus originalStatus = createTestCardStatus(1L, "ACTIVE");
		Card existingCard = createTestCard(cardId, originalOwner, originalStatus, BigDecimal.valueOf(1000.00));

		AdminCardResponse expectedResponse = new AdminCardResponse(
				cardId, "encryptedPan", "panHash", "Only Name Updated",
				LocalDate.of(2026, 6, 30), "ACTIVE", BigDecimal.valueOf(2000.00),
				1L, "original@example.com"
		);

		when(cardRepository.findById(cardId)).thenReturn(Optional.of(existingCard));
		when(cardRepository.save(existingCard)).thenReturn(existingCard);
		when(cardMapper.toAdminDtoWithMaskedPan(existingCard, panCryptoService)).thenReturn(expectedResponse);

		AdminCardResponse result = cardService.update(cardId, request);

		assertNotNull(result);
		assertEquals("Only Name Updated", existingCard.getHolderName());
		assertEquals(BigDecimal.valueOf(2000.00), existingCard.getBalance());
		assertEquals(originalOwner, existingCard.getOwner());
		assertEquals(originalStatus, existingCard.getStatus());
		assertEquals(LocalDate.now().plusYears(1), existingCard.getExpiry());
	}

	@Test
	void updateCardWithNullBalanceShouldSetZeroBalance() {
		Long cardId = 1L;
		CardUpdateRequest request = new CardUpdateRequest();
		request.setBalance(null);

		User owner = createTestUser(1L, "owner@example.com");
		CardStatus status = createTestCardStatus(1L, "ACTIVE");
		Card existingCard = createTestCard(cardId, owner, status, BigDecimal.ZERO);

		when(cardRepository.findById(cardId)).thenReturn(Optional.of(existingCard));
		when(cardRepository.save(existingCard)).thenReturn(existingCard);
		when(cardMapper.toAdminDtoWithMaskedPan(existingCard, panCryptoService)).thenReturn(any(AdminCardResponse.class));

		cardService.update(cardId, request);

		assertEquals(BigDecimal.ZERO, existingCard.getBalance());
	}

	@Test
	void updateNonExistentCardShouldThrowNotFoundException() {
		Long cardId = 999L;
		CardUpdateRequest request = new CardUpdateRequest();
		request.setHolderName("Non Existent");

		when(cardRepository.findById(cardId)).thenReturn(Optional.empty());

		assertThrows(NotFoundException.class, () -> cardService.update(cardId, request));
		verify(cardRepository, never()).save(any(Card.class));
	}

	@Test
	void getUserCardByIdShouldReturnCardForValidUser() {
		Long userId = 1L;
		Long cardId = 1L;

		User owner = createTestUser(userId, "user@example.com");
		CardStatus status = createTestCardStatus(1L, "ACTIVE");
		Card card = createTestCard(cardId, owner, status, BigDecimal.valueOf(1000.00));

		CardResponse expectedResponse = CardResponse.builder()
				.id(cardId)
				.maskedPan("************1234")
				.holderName("User Card")
				.balance(BigDecimal.valueOf(1000.00))
				.build();

		when(cardRepository.findByIdAndOwnerIdAndDeletedFalse(cardId, userId))
				.thenReturn(Optional.of(card));
		when(cardMapper.toDtoWithMaskedPan(card, panCryptoService)).thenReturn(expectedResponse);

		CardResponse result = cardService.getUserCardById(userId, cardId);

		assertNotNull(result);
		assertEquals(expectedResponse, result);
		assertEquals(cardId, result.getId());
	}

	@Test
	void getUserCardByIdForNonExistentCardShouldThrowNotFoundException() {
		Long userId = 1L;
		Long cardId = 999L;

		when(cardRepository.findByIdAndOwnerIdAndDeletedFalse(cardId, userId))
				.thenReturn(Optional.empty());

		assertThrows(NotFoundException.class, () -> cardService.getUserCardById(userId, cardId));
	}

	@Test
	void getUserCardByIdForWrongUserShouldThrowNotFoundException() {
		Long userId = 1L;
		Long cardId = 1L;
		Long wrongUserId = 2L;

		when(cardRepository.findByIdAndOwnerIdAndDeletedFalse(cardId, wrongUserId))
				.thenReturn(Optional.empty());

		assertThrows(NotFoundException.class, () -> cardService.getUserCardById(wrongUserId, cardId));
	}

	@Test
	void getUserCardByIdForDeletedCardShouldThrowNotFoundException() {
		Long userId = 1L;
		Long cardId = 1L;

		when(cardRepository.findByIdAndOwnerIdAndDeletedFalse(cardId, userId))
				.thenReturn(Optional.empty());

		assertThrows(NotFoundException.class, () -> cardService.getUserCardById(userId, cardId));
	}

	@Test
	void getUserCardsWithPaginationShouldReturnPage() {
		Long userId = 1L;
		CardFilterParams params = new CardFilterParams();
		params.setStatus("ACTIVE");

		PaginationRequest paginationRequest = new PaginationRequest();
		paginationRequest.setOffset(0);
		paginationRequest.setLimit(10);
		Pageable pageable = paginationRequest.toPageable();

		User owner = createTestUser(userId, "user@example.com");
		CardStatus status = createTestCardStatus(1L, "ACTIVE");
		Card card = createTestCard(1L, owner, status, BigDecimal.valueOf(1000.00));
		Page<Card> cardPage = new PageImpl<>(List.of(card));

		CardResponse cardResponse = CardResponse.builder()
				.id(1L)
				.maskedPan("************1111")
				.holderName("Test Card")
				.build();

		when(cardRepository.findAll(any(Specification.class), eq(pageable))).thenReturn(cardPage);
		when(cardMapper.toDtoWithMaskedPan(card, panCryptoService)).thenReturn(cardResponse);

		Page<CardResponse> result = cardService.getUserCards(userId, params, paginationRequest);

		assertNotNull(result);
		assertEquals(1, result.getTotalElements());
		verify(cardRepository).findAll(any(Specification.class), eq(pageable));
	}

	@Test
	void getUserCardsWithNullPaginationShouldUseDefaults() {
		Long userId = 1L;
		CardFilterParams params = new CardFilterParams();

		User owner = createTestUser(userId, "user@example.com");
		CardStatus status = createTestCardStatus(1L, "ACTIVE");
		Card card = createTestCard(1L, owner, status, BigDecimal.valueOf(1000.00));
		Page<Card> cardPage = new PageImpl<>(List.of(card));

		CardResponse cardResponse = CardResponse.builder().id(1L).build();

		when(cardRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(cardPage);
		when(cardMapper.toDtoWithMaskedPan(card, panCryptoService)).thenReturn(cardResponse);

		Page<CardResponse> result = cardService.getUserCards(userId, params, (PaginationRequest) null);

		assertNotNull(result);
		verify(cardRepository).findAll(any(Specification.class), any(Pageable.class));
	}

	@Test
	void getUserCardsWithPageableShouldReturnPage() {
		Long userId = 1L;
		CardFilterParams params = new CardFilterParams();
		Pageable pageable = PageRequest.of(0, 10);

		User owner = createTestUser(userId, "user@example.com");
		CardStatus status = createTestCardStatus(1L, "ACTIVE");
		Card card = createTestCard(1L, owner, status, BigDecimal.valueOf(1000.00));
		Page<Card> cardPage = new PageImpl<>(List.of(card));

		CardResponse cardResponse = CardResponse.builder().id(1L).build();

		when(cardRepository.findAll(any(Specification.class), eq(pageable))).thenReturn(cardPage);
		when(cardMapper.toDtoWithMaskedPan(card, panCryptoService)).thenReturn(cardResponse);

		Page<CardResponse> result = cardService.getUserCards(userId, params, pageable);

		assertNotNull(result);
		assertEquals(1, result.getTotalElements());
		verify(cardRepository).findAll(any(Specification.class), eq(pageable));
	}

	@Test
	void requestBlockShouldChangeStatusToBlockRequested() {
		Long userId = 1L;
		Long cardId = 1L;

		User owner = createTestUser(userId, "owner@example.com");
		CardStatus activeStatus = createTestCardStatus(1L, "ACTIVE");
		Card card = createTestCard(cardId, owner, activeStatus, BigDecimal.valueOf(1000.00));

		CardStatus blockRequestedStatus = createTestCardStatus(3L, "BLOCK_REQUESTED");

		when(cardRepository.findByIdAndOwnerIdAndDeletedFalse(cardId, userId))
				.thenReturn(Optional.of(card));
		when(cardStatusRepository.findByName("BLOCK_REQUESTED"))
				.thenReturn(Optional.of(blockRequestedStatus));
		when(cardRepository.save(card)).thenReturn(card);

		cardService.requestBlock(userId, cardId);

		assertEquals(blockRequestedStatus, card.getStatus());
		verify(cardRepository).save(card);
	}

	@Test
	void requestBlockForNonExistentCardShouldThrowNotFoundException() {
		Long userId = 1L;
		Long cardId = 999L;

		when(cardRepository.findByIdAndOwnerIdAndDeletedFalse(cardId, userId))
				.thenReturn(Optional.empty());

		assertThrows(NotFoundException.class, () -> cardService.requestBlock(userId, cardId));
		verify(cardRepository, never()).save(any(Card.class));
	}

	@Test
	void getCardsWithFiltersShouldReturnAdminPage() {
		CardFilterParams params = new CardFilterParams();
		params.setStatus("ACTIVE");
		params.setMinBalance(BigDecimal.valueOf(100));
		params.setMaxBalance(BigDecimal.valueOf(5000));

		Pageable pageable = PageRequest.of(0, 10);

		User owner = createTestUser(1L, "owner@example.com");
		CardStatus status = createTestCardStatus(1L, "ACTIVE");
		Card card = createTestCard(1L, owner, status, BigDecimal.valueOf(1000.00));
		Page<Card> cardPage = new PageImpl<>(List.of(card));

		AdminCardResponse adminResponse = new AdminCardResponse(
				1L, "encryptedPan", "panHash", "Admin Card",
				LocalDate.now().plusYears(1), "ACTIVE", BigDecimal.valueOf(1000),
				1L, "admin@example.com"
		);

		when(cardRepository.findAll(any(Specification.class), eq(pageable))).thenReturn(cardPage);
		when(cardMapper.toAdminDtoWithMaskedPan(card, panCryptoService)).thenReturn(adminResponse);

		Page<AdminCardResponse> result = cardService.getCards(params, pageable);

		assertNotNull(result);
		assertEquals(1, result.getTotalElements());
		verify(cardRepository).findAll(any(Specification.class), eq(pageable));
	}

	@Test
	void getCardByIdShouldReturnAdminCardResponse() {
		Long cardId = 1L;

		User owner = createTestUser(1L, "owner@example.com");
		CardStatus status = createTestCardStatus(1L, "ACTIVE");
		Card card = createTestCard(cardId, owner, status, BigDecimal.valueOf(2000.00));

		AdminCardResponse expectedResponse = new AdminCardResponse(
				cardId, "encryptedPan", "panHash", "Admin View Card",
				LocalDate.now().plusYears(2), "ACTIVE", BigDecimal.valueOf(2000),
				1L, "owner@example.com"
		);

		when(cardRepository.findById(cardId)).thenReturn(Optional.of(card));
		when(cardMapper.toAdminDtoWithMaskedPan(card, panCryptoService)).thenReturn(expectedResponse);

		AdminCardResponse result = cardService.getCardById(cardId);

		assertNotNull(result);
		assertEquals(expectedResponse, result);
	}

	@Test
	void getCardByIdForNonExistentCardShouldThrowNotFoundException() {
		Long cardId = 999L;

		when(cardRepository.findById(cardId)).thenReturn(Optional.empty());

		assertThrows(NotFoundException.class, () -> cardService.getCardById(cardId));
	}

	@Test
	void blockCardShouldChangeStatusToBlocked() {
		Long cardId = 1L;

		User owner = createTestUser(1L, "owner@example.com");
		CardStatus activeStatus = createTestCardStatus(1L, "ACTIVE");
		Card card = createTestCard(cardId, owner, activeStatus, BigDecimal.valueOf(1000.00));

		CardStatus blockedStatus = createTestCardStatus(2L, "BLOCKED");

		when(cardRepository.findById(cardId)).thenReturn(Optional.of(card));
		when(cardStatusRepository.findByName("BLOCKED")).thenReturn(Optional.of(blockedStatus));
		when(cardRepository.save(card)).thenReturn(card);

		cardService.block(cardId);

		assertEquals(blockedStatus, card.getStatus());
		verify(cardRepository).save(card);
	}

	@Test
	void activateCardShouldChangeStatusToActive() {
		Long cardId = 1L;

		User owner = createTestUser(1L, "owner@example.com");
		CardStatus blockedStatus = createTestCardStatus(2L, "BLOCKED");
		Card card = createTestCard(cardId, owner, blockedStatus, BigDecimal.valueOf(1000.00));

		CardStatus activeStatus = createTestCardStatus(1L, "ACTIVE");

		when(cardRepository.findById(cardId)).thenReturn(Optional.of(card));
		when(cardStatusRepository.findByName("ACTIVE")).thenReturn(Optional.of(activeStatus));
		when(cardRepository.save(card)).thenReturn(card);

		cardService.activate(cardId);

		assertEquals(activeStatus, card.getStatus());
		verify(cardRepository).save(card);
	}

	@Test
	void activateBlockedCardWhenCardIsBlockedShouldActivate() {
		Long cardId = 1L;

		User owner = createTestUser(1L, "owner@example.com");
		CardStatus blockedStatus = createTestCardStatus(2L, "BLOCKED");
		Card card = createTestCard(cardId, owner, blockedStatus, BigDecimal.valueOf(1000.00));

		CardStatus activeStatus = createTestCardStatus(1L, "ACTIVE");

		when(cardRepository.findById(cardId)).thenReturn(Optional.of(card));
		when(cardStatusRepository.findByName("ACTIVE")).thenReturn(Optional.of(activeStatus));
		when(cardRepository.save(card)).thenReturn(card);

		cardService.activateBlockedCard(cardId);

		assertEquals(activeStatus, card.getStatus());
		verify(cardRepository).save(card);
	}

	@Test
	void activateBlockedCardWhenCardIsNotBlockedShouldThrowException() {
		Long cardId = 1L;

		User owner = createTestUser(1L, "owner@example.com");
		CardStatus activeStatus = createTestCardStatus(1L, "ACTIVE");
		Card card = createTestCard(cardId, owner, activeStatus, BigDecimal.valueOf(1000.00));

		when(cardRepository.findById(cardId)).thenReturn(Optional.of(card));

		assertThrows(InvalidOperationException.class, () -> cardService.activateBlockedCard(cardId));
		verify(cardRepository, never()).save(any(Card.class));
	}

	@Test
	void softDeleteCardShouldMarkAsDeleted() {
		Long cardId = 1L;

		User owner = createTestUser(1L, "owner@example.com");
		CardStatus status = createTestCardStatus(1L, "ACTIVE");
		Card card = createTestCard(cardId, owner, status, BigDecimal.valueOf(1000.00));
		card.setDeleted(false);

		when(cardRepository.findById(cardId)).thenReturn(Optional.of(card));
		when(cardRepository.save(card)).thenReturn(card);

		cardService.softDelete(cardId);

		assertTrue(card.getDeleted());
		verify(cardRepository).save(card);
	}

	@Test
	void getCardStatusesShouldReturnPageOfStatuses() {
		Pageable pageable = PageRequest.of(0, 10);

		CardStatus status = createTestCardStatus(1L, "ACTIVE");
		Page<CardStatus> statusPage = new PageImpl<>(List.of(status));

		CardStatusResponse statusResponse = new CardStatusResponse();
		statusResponse.setName("ACTIVE");

		when(cardStatusRepository.findAll(pageable)).thenReturn(statusPage);
		when(cardStatusMapper.toDto(status)).thenReturn(statusResponse);

		Page<CardStatusResponse> result = cardService.getCardStatuses(pageable);

		assertNotNull(result);
		assertEquals(1, result.getTotalElements());
		verify(cardStatusRepository).findAll(pageable);
	}

	@Test
	void findCardStatusByNameWhenNotFoundShouldThrowNotFoundException() {
		String statusName = "NON_EXISTENT_STATUS";

		when(cardStatusRepository.findByName(statusName)).thenReturn(Optional.empty());

		assertThrows(NotFoundException.class, () -> cardService.findCardStatusByName(statusName));
	}

	@Test
	void findCardStatusByIdWhenNotFoundShouldThrowNotFoundException() {
		Long statusId = 999L;

		when(cardStatusRepository.findById(statusId)).thenReturn(Optional.empty());

		assertThrows(NotFoundException.class, () -> cardService.findCardStatusById(statusId));
	}

	@Test
	void findCardByIdWhenNotFoundShouldThrowNotFoundException() {
		Long cardId = 999L;

		when(cardRepository.findById(cardId)).thenReturn(Optional.empty());

		assertThrows(NotFoundException.class, () -> cardService.findCardById(cardId));
	}

	@Test
	void validateFilterParamsWithInvalidBalanceRangeShouldThrowException() {
		CardFilterParams params = new CardFilterParams();
		params.setMinBalance(BigDecimal.valueOf(1000));
		params.setMaxBalance(BigDecimal.valueOf(500));

		Pageable pageable = PageRequest.of(0, 10);

		assertThrows(InvalidOperationException.class, () -> cardService.getCards(params, pageable));
	}

	@Test
	void validateFilterParamsWithInvalidDateRangeShouldThrowException() {
		CardFilterParams params = new CardFilterParams();
		params.setExpiryFrom(LocalDate.of(2025, 1, 1));
		params.setExpiryTo(LocalDate.of(2024, 1, 1));

		Pageable pageable = PageRequest.of(0, 10);

		assertThrows(InvalidOperationException.class, () -> cardService.getCards(params, pageable));
	}

	@Test
	void searchCardsWithFixedOwnerIdShouldApplyOwnerFilter() {
		CardFilterParams params = new CardFilterParams();
		params.setStatus("ACTIVE");

		Pageable pageable = PageRequest.of(0, 10);
		Long fixedOwnerId = 1L;

		User owner = createTestUser(fixedOwnerId, "owner@example.com");
		CardStatus status = createTestCardStatus(1L, "ACTIVE");
		Card card = createTestCard(1L, owner, status, BigDecimal.valueOf(1000.00));
		Page<Card> cardPage = new PageImpl<>(List.of(card));

		CardResponse cardResponse = CardResponse.builder().id(1L).build();

		when(cardRepository.findAll(any(Specification.class), eq(pageable))).thenReturn(cardPage);
		when(cardMapper.toDtoWithMaskedPan(card, panCryptoService)).thenReturn(cardResponse);

		Page<CardResponse> result = cardService.getUserCards(fixedOwnerId, params, pageable);

		assertNotNull(result);
		verify(cardRepository).findAll(any(Specification.class), eq(pageable));
	}

	@Test
	void searchCardsWithNullParamsShouldUseDefaults() {
		Pageable pageable = PageRequest.of(0, 10);
		Long fixedOwnerId = 1L;

		User owner = createTestUser(fixedOwnerId, "owner@example.com");
		CardStatus status = createTestCardStatus(1L, "ACTIVE");
		Card card = createTestCard(1L, owner, status, BigDecimal.valueOf(1000.00));
		Page<Card> cardPage = new PageImpl<>(List.of(card));

		CardResponse cardResponse = CardResponse.builder().id(1L).build();

		when(cardRepository.findAll(any(Specification.class), eq(pageable))).thenReturn(cardPage);
		when(cardMapper.toDtoWithMaskedPan(card, panCryptoService)).thenReturn(cardResponse);

		Page<CardResponse> result = cardService.getUserCards(fixedOwnerId, null, pageable);

		assertNotNull(result);
		verify(cardRepository).findAll(any(Specification.class), eq(pageable));
	}

	@Test
	void searchCardsWithNullPageableShouldUseDefaults() {
		CardFilterParams params = new CardFilterParams();
		Long fixedOwnerId = 1L;

		User owner = createTestUser(fixedOwnerId, "owner@example.com");
		CardStatus status = createTestCardStatus(1L, "ACTIVE");
		Card card = createTestCard(1L, owner, status, BigDecimal.valueOf(1000.00));
		Page<Card> cardPage = new PageImpl<>(List.of(card));

		CardResponse cardResponse = CardResponse.builder().id(1L).build();

		when(cardRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(cardPage);
		when(cardMapper.toDtoWithMaskedPan(card, panCryptoService)).thenReturn(cardResponse);

		Page<CardResponse> result = cardService.getUserCards(fixedOwnerId, params, (Pageable) null);

		assertNotNull(result);
		verify(cardRepository).findAll(any(Specification.class), any(Pageable.class));
	}
}