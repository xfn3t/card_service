package ru.em.cardservice.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import ru.em.cardservice.dto.auth.request.AuthRequest;
import ru.em.cardservice.dto.auth.request.ChangePasswordRequest;
import ru.em.cardservice.dto.auth.request.RefreshRequest;
import ru.em.cardservice.dto.auth.response.AuthResponse;
import ru.em.cardservice.dto.user.request.UserCreateRequest;
import ru.em.cardservice.security.UserDetailsImpl;
import ru.em.cardservice.service.AuthService;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Tag(name = "Аутентификация", description = "Эндпоинты регистрации и авторизации пользователей")
public class AuthController {

	private final AuthService authService;

	@Operation(summary = "Регистрация пользователя", tags = {"Пользователь"})
	@PostMapping("/register")
	public ResponseEntity<AuthResponse> register(@RequestBody UserCreateRequest userCreateRequest) {
		return ResponseEntity.ok(authService.register(userCreateRequest));
	}

	@Operation(summary = "Изменение пароля", tags = {"Пользователь"})
	@PostMapping("/change-password")
	@PreAuthorize("isAuthenticated()")
	public ResponseEntity<?> changePassword(
			@Valid @RequestBody ChangePasswordRequest changePasswordRequest,
			@AuthenticationPrincipal UserDetailsImpl userDetails) {
		authService.changePassword(userDetails.getId(), changePasswordRequest.getNewPassword());
		return ResponseEntity.ok().build();
	}

	@Operation(summary = "Авторизация пользователя", tags = {"Пользователь"})
	@PostMapping("/login")
	public ResponseEntity<AuthResponse> login(@RequestBody AuthRequest authRequest) {
		return ResponseEntity.ok(authService.login(authRequest));
	}

	@Operation(summary = "Обновление токена", tags = {"Пользователь"})
	@PostMapping("/refresh")
	public ResponseEntity<AuthResponse> refresh(@RequestBody RefreshRequest refreshRequest) {
		return ResponseEntity.ok(authService.refresh(refreshRequest));
	}
}
