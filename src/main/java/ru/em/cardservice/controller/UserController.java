package ru.em.cardservice.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import ru.em.cardservice.service.UserService;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
@Validated
@Tag(name = "Пользователи", description = "Эндпоинты для работы с пользователями (только админ)")
public class UserController {

	private final UserService userService;

	@Operation(summary = "Получить пользователя по ID", tags = {"Администрирование"})
	@GetMapping("/{id}")
	@PreAuthorize("hasRole('ADMIN')")
	public ResponseEntity<?> get(@PathVariable @Min(1) Long id) {
		return ResponseEntity.ok(userService.findById(id));
	}
}
