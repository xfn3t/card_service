package ru.em.cardservice.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import ru.em.cardservice.dto.card.param.CardFilterParams;
import ru.em.cardservice.dto.card.request.CardCreateRequest;
import ru.em.cardservice.dto.card.request.CardUpdateRequest;
import ru.em.cardservice.dto.global.param.PaginationRequest;
import ru.em.cardservice.security.UserDetailsImpl;
import ru.em.cardservice.service.CardService;
import ru.em.cardservice.util.PaginationUtils;

@RestController
@RequestMapping("/api/cards")
@RequiredArgsConstructor
@Validated
@Tag(name = "Карты", description = "Эндпоинты для работы с картами")
public class CardController {

	private final CardService cardService;

	// USER
	@Operation(summary = "Получить карты пользователя", tags = {"Пользователь"})
	@GetMapping
	public ResponseEntity<?> getUserCards(@ModelAttribute @Valid CardFilterParams filters,
										  @RequestParam(required = false) @Valid PaginationRequest pagination,
										  @AuthenticationPrincipal UserDetailsImpl userDetails) {
		return ResponseEntity.ok(
				cardService.getUserCards(userDetails.getId(), filters, PaginationUtils.toPageable(pagination))
		);
	}

	@Operation(summary = "Получить карту по ID (для владельца)", tags = {"Пользователь"})
	@GetMapping("/{id}")
	public ResponseEntity<?> getCardById(@PathVariable @Min(1) Long id,
										 @AuthenticationPrincipal UserDetailsImpl userDetails) {
		return ResponseEntity.ok(cardService.getUserCardById(userDetails.getId(), id));
	}

	@Operation(summary = "Список статусов карт", tags = {"Пользователь"})
	@GetMapping("/statuses")
	public ResponseEntity<?> getStatuses(@RequestParam(required = false) @Valid PaginationRequest pagination) {
		return ResponseEntity.ok(cardService.getCardStatuses(PaginationUtils.toPageable(pagination)));
	}

	@Operation(summary = "Запрос на блокировку карты", tags = {"Пользователь"})
	@PostMapping("/{id}/request-block")
	public ResponseEntity<?> requestBlock(@PathVariable @Min(1) Long id,
										  @AuthenticationPrincipal UserDetailsImpl userDetails) {
		cardService.requestBlock(userDetails.getId(), id);
		return ResponseEntity.noContent().build();
	}

	// ADMIN
	@Operation(summary = "Создать карту (ADMIN)", tags = {"Администрирование"})
	@PostMapping
	@PreAuthorize("hasRole('ADMIN')")
	public ResponseEntity<?> create(@RequestBody @Valid CardCreateRequest request) {
		return ResponseEntity.status(201).body(cardService.create(request));
	}

	@Operation(summary = "Обновить карту (ADMIN)", tags = {"Администрирование"})
	@PutMapping("/{id}")
	@PreAuthorize("hasRole('ADMIN')")
	public ResponseEntity<?> update(@PathVariable @Min(1) Long id,
									@RequestBody @Valid CardUpdateRequest request) {
		return ResponseEntity.ok(cardService.update(id, request));
	}

	@Operation(summary = "Поиск карт (ADMIN)", tags = {"Администрирование"})
	@GetMapping("/search")
	@PreAuthorize("hasRole('ADMIN')")
	public ResponseEntity<?> getCards(@ModelAttribute @Valid CardFilterParams filters,
									  @RequestParam(required = false) @Valid PaginationRequest pagination) {
		return ResponseEntity.ok(cardService.getCards(filters, PaginationUtils.toPageable(pagination)));
	}

	@Operation(summary = "Получить карту по ID (ADMIN)", tags = {"Администрирование"})
	@GetMapping("/admin/{id}")
	@PreAuthorize("hasRole('ADMIN')")
	public ResponseEntity<?> getCardByIdAdmin(@PathVariable @Min(1) Long id) {
		return ResponseEntity.ok(cardService.getCardById(id));
	}

	@Operation(summary = "Блокировка карты (ADMIN)", tags = {"Администрирование"})
	@PostMapping("/{id}/block")
	@PreAuthorize("hasRole('ADMIN')")
	public ResponseEntity<?> blockCard(@PathVariable @Min(1) Long id) {
		cardService.block(id);
		return ResponseEntity.noContent().build();
	}

	@Operation(summary = "Активировать карту (ADMIN)", tags = {"Администрирование"})
	@PostMapping("/{id}/activate")
	@PreAuthorize("hasRole('ADMIN')")
	public ResponseEntity<?> activateCard(@PathVariable @Min(1) Long id) {
		cardService.activate(id);
		return ResponseEntity.noContent().build();
	}

	@Operation(summary = "Активировать заблокированную карту (ADMIN)", tags = {"Администрирование"})
	@PostMapping("/{id}/activate-blocked")
	@PreAuthorize("hasRole('ADMIN')")
	public ResponseEntity<?> activateBlockedCard(@PathVariable @Min(1) Long id) {
		cardService.activateBlockedCard(id);
		return ResponseEntity.noContent().build();
	}

	@Operation(summary = "Удалить карту (ADMIN)", tags = {"Администрирование"})
	@DeleteMapping("/{id}")
	@PreAuthorize("hasRole('ADMIN')")
	public ResponseEntity<?> deleteCard(@PathVariable @Min(1) Long id) {
		cardService.softDelete(id);
		return ResponseEntity.noContent().build();
	}
}