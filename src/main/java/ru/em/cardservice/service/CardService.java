package ru.em.cardservice.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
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
import ru.em.cardservice.repository.specification.CardSpecifications;
import ru.em.cardservice.util.PanCryptoService;

import java.util.function.Function;

@Service
@RequiredArgsConstructor
public class CardService {

	private final CardRepository cardRepository;
	private final UserService userService;
	private final CardStatusRepository cardStatusRepository;
	private final PanCryptoService panCryptoService;
	private final CardMapper cardMapper;
	private final CardStatusMapper cardStatusMapper;

	public CardStatus findCardStatusByName(String name) {
		return cardStatusRepository.findByName(name)
				.orElseThrow(() -> new NotFoundException("Status '" + name + "' not found"));
	}

	public CardStatus findCardStatusById(Long id) {
		return cardStatusRepository.findById(id)
				.orElseThrow(() -> new NotFoundException("Status with ID " + id + " not found"));
	}

	public Card findCardById(Long id) {
		return cardRepository.findById(id)
				.orElseThrow(() -> new NotFoundException("Card not found"));
	}

	@Transactional
	public CardResponse create(CardCreateRequest req) {
		if (req.getPan() == null) {
			req.setPan(panCryptoService.generateValidCardNumber());
		} else if (!panCryptoService.isValidLuhn(req.getPan())) {
			throw new InvalidOperationException("Invalid card number");
		}

		String panHash = panCryptoService.hashPan(req.getPan());
		if (cardRepository.findByPanHash(panHash).isPresent()) {
			throw new AlreadyExistsException("Card with this number already exists");
		}

		Card card = new Card();
		card.setPanEncrypted(panCryptoService.encrypt(req.getPan()));
		card.setPanHash(panHash);
		card.setHolderName(req.getHolderName());
		card.setExpiry(req.getExpiry());
		card.setBalance(req.getBalance());

		User owner = userService.findEntityById(req.getOwnerId());
		card.setOwner(owner);

		CardStatus status = (req.getStatusId() == null)
				? findCardStatusByName("ACTIVE")
				: findCardStatusById(req.getStatusId());

		card.setStatus(status);
		cardRepository.save(card);
		return cardMapper.toDtoWithMaskedPan(card, panCryptoService);
	}

	@Transactional
	public AdminCardResponse update(Long cardId, CardUpdateRequest request) {
		Card card = findCardById(cardId);

		if (request.getHolderName() != null) {
			card.setHolderName(request.getHolderName());
		}
		if (request.getExpiry() != null) {
			card.setExpiry(request.getExpiry());
		}
		if (request.getBalance() != null) {
			card.setBalance(request.getBalance());
		}
		if (request.getOwnerId() != null) {
			User newOwner = userService.findEntityById(request.getOwnerId());
			card.setOwner(newOwner);
		}
		if (request.getStatusId() != null) {
			CardStatus newStatus = findCardStatusById(request.getStatusId());
			card.setStatus(newStatus);
		}

		cardRepository.save(card);
		return cardMapper.toAdminDtoWithMaskedPan(card, panCryptoService);
	}

	@Transactional(readOnly = true)
	public CardResponse getUserCardById(Long userId, Long cardId) {
		Card card = cardRepository.findByIdAndOwnerIdAndDeletedFalse(cardId, userId)
				.orElseThrow(() -> new NotFoundException("Card not found"));
		return cardMapper.toDtoWithMaskedPan(card, panCryptoService);
	}

	@Transactional(readOnly = true)
	public Page<CardResponse> getUserCards(Long userId, CardFilterParams params, Pageable pageable) {
		return searchCards(params, pageable, userId,
				card -> cardMapper.toDtoWithMaskedPan(card, panCryptoService));
	}

	@Transactional(readOnly = true)
	public Page<CardResponse> getUserCards(Long userId, CardFilterParams params, PaginationRequest paginationRequest) {

		if (paginationRequest == null)
			paginationRequest = new PaginationRequest();

		return getUserCards(userId, params, paginationRequest.toPageable());
	}

	@Transactional
	public void requestBlock(Long userId, Long cardId) {
		Card card = cardRepository.findByIdAndOwnerIdAndDeletedFalse(cardId, userId)
				.orElseThrow(() -> new NotFoundException("Card not found"));

		CardStatus status = findCardStatusByName("BLOCK_REQUESTED");
		card.setStatus(status);
		cardRepository.save(card);
	}

	@Transactional(readOnly = true)
	public Page<AdminCardResponse> getCards(CardFilterParams params, Pageable pageable) {
		return searchCards(params, pageable, null,
				card -> cardMapper.toAdminDtoWithMaskedPan(card, panCryptoService));
	}

	@Transactional(readOnly = true)
	public AdminCardResponse getCardById(Long id) {
		Card card = findCardById(id);
		return cardMapper.toAdminDtoWithMaskedPan(card, panCryptoService);
	}

	@Transactional
	public void block(Long cardId) {
		Card card = findCardById(cardId);
		CardStatus status = findCardStatusByName("BLOCKED");
		card.setStatus(status);
		cardRepository.save(card);
	}

	@Transactional
	public void activate(Long cardId) {
		Card card = findCardById(cardId);
		CardStatus status = findCardStatusByName("ACTIVE");
		card.setStatus(status);
		cardRepository.save(card);
	}

	@Transactional
	public void activateBlockedCard(Long cardId) {
		Card card = findCardById(cardId);

		// Проверяем, что карта действительно заблокирована
		if (!"BLOCKED".equals(card.getStatus().getName())) {
			throw new InvalidOperationException("Can only activate cards with BLOCKED status");
		}

		CardStatus status = findCardStatusByName("ACTIVE");
		card.setStatus(status);
		cardRepository.save(card);
	}

	@Transactional
	public void softDelete(Long cardId) {
		Card card = findCardById(cardId);
		card.setDeleted(true);
		cardRepository.save(card);
	}

	@Transactional(readOnly = true)
	public Page<CardStatusResponse> getCardStatuses(Pageable pageable) {
		return cardStatusRepository.findAll(pageable)
				.map(cardStatusMapper::toDto);
	}

	private <T> Page<T> searchCards(CardFilterParams params, Pageable pageable,
									Long fixedOwnerId, Function<Card, T> mapper) {
		if (params == null) {
			params = new CardFilterParams();
		}
		if (pageable == null) {
			pageable = new PaginationRequest().toPageable();
		}

		validateFilterParams(params);
		Specification<Card> spec = buildCardSpecification(params, fixedOwnerId);
		return cardRepository.findAll(spec, pageable).map(mapper);
	}

	private void validateFilterParams(CardFilterParams params) {
		if (params.getMinBalance() != null && params.getMaxBalance() != null &&
				params.getMinBalance().compareTo(params.getMaxBalance()) > 0) {
			throw new InvalidOperationException("Minimum balance cannot be greater than maximum balance");
		}
		if (params.getExpiryFrom() != null && params.getExpiryTo() != null &&
				params.getExpiryFrom().isAfter(params.getExpiryTo())) {
			throw new InvalidOperationException("Expiry from date cannot be after expiry to date");
		}
	}

	private Specification<Card> buildCardSpecification(CardFilterParams params, Long fixedOwnerId) {
		Long ownerId = fixedOwnerId != null ? fixedOwnerId : params.getOwnerId();

		return Specification.where(CardSpecifications.deleted(params.getDeleted()))
				.and(CardSpecifications.hasStatus(params.getStatus()))
				.and(CardSpecifications.hasOwner(ownerId))
				.and(CardSpecifications.expiryBetween(params.getExpiryFrom(), params.getExpiryTo()))
				.and(CardSpecifications.balanceBetween(params.getMinBalance(), params.getMaxBalance()));
	}
}