package ru.em.cardservice.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import ru.em.cardservice.dto.transfer.request.TransferRequest;
import ru.em.cardservice.dto.transfer.response.TransferResponse;
import ru.em.cardservice.security.UserDetailsImpl;
import ru.em.cardservice.service.TransferService;

@RestController
@RequestMapping("/api/transfers")
@RequiredArgsConstructor
@Tag(name = "Переводы", description = "Эндпоинты для работы с переводами")
public class TransferController {

	private final TransferService transferService;

	@Operation(summary = "Совершить перевод", tags = {"Пользователь"})
	@PostMapping
	public ResponseEntity<TransferResponse> transfer(@Valid @RequestBody TransferRequest transferRequest,
													 @AuthenticationPrincipal UserDetailsImpl userDetails) {
		return ResponseEntity.ok(transferService.transfer(userDetails.getId(), transferRequest));
	}

	@Operation(summary = "Список переводов пользователя", tags = {"Пользователь"})
	@GetMapping
	public ResponseEntity<?> getUserTransfers(@AuthenticationPrincipal UserDetailsImpl userDetails,
											  @RequestParam(defaultValue = "0") int page,
											  @RequestParam(defaultValue = "10") int size) {
		return ResponseEntity.ok(transferService.getUserTransfers(
				userDetails.getId(), PageRequest.of(page, size)));
	}
}
