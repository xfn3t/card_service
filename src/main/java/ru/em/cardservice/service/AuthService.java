package ru.em.cardservice.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.em.cardservice.dto.user.response.UserResponse;
import ru.em.cardservice.entity.security.RefreshToken;
import ru.em.cardservice.entity.user.Role;
import ru.em.cardservice.exception.UnauthorizedException;
import ru.em.cardservice.repository.RefreshTokenRepository;
import ru.em.cardservice.dto.auth.request.AuthRequest;
import ru.em.cardservice.dto.auth.request.RefreshRequest;
import ru.em.cardservice.dto.user.request.UserCreateRequest;
import ru.em.cardservice.dto.auth.response.AuthResponse;
import ru.em.cardservice.security.JwtUtils;
import org.springframework.security.crypto.password.PasswordEncoder;
import lombok.RequiredArgsConstructor;
import ru.em.cardservice.entity.user.User;

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AuthService {

	private final UserService userService;
	private final RefreshTokenRepository refreshTokenRepository;
	private final JwtUtils jwtUtils;
	private final PasswordEncoder passwordEncoder;

	@Transactional
	public AuthResponse register(UserCreateRequest userCreateRequest) {
		Set<String> rol = userCreateRequest.getRoles();

		if (rol == null) rol = new HashSet<>();
		rol.add("USER");
		userCreateRequest.setRoles(rol);

		UserResponse user = userService.createUser(userCreateRequest);
		String accessToken = jwtUtils.generateAccessToken(user.getId(), rol.stream().toList());
		RefreshToken refreshToken = jwtUtils.createRefreshToken(userService.findByEmail(user.getEmail()));
		return new AuthResponse(accessToken, refreshToken.getToken());
	}

	@Transactional
	public AuthResponse login(AuthRequest authRequest) {
		User user = userService.findByEmail(authRequest.getEmail());

		if (!passwordEncoder.matches(authRequest.getPassword(), user.getPassword())) {
			throw new UnauthorizedException("Invalid credentials");
		}

		var roles = user.getRoles().stream()
				.map(Role::getName)
				.collect(Collectors.toList());

		String accessToken = jwtUtils.generateAccessToken(user.getId(), roles);
		RefreshToken refreshToken = jwtUtils.createRefreshToken(user);
		return new AuthResponse(accessToken, refreshToken.getToken());
	}

	@Transactional
	public AuthResponse refresh(RefreshRequest refreshRequest) {
		RefreshToken refreshToken = refreshTokenRepository.findByToken(refreshRequest.getRefreshToken())
				.orElseThrow(() -> new UnauthorizedException("Invalid refresh token"));

		if (refreshToken.getExpiry().isBefore(Instant.now())) {
			refreshTokenRepository.delete(refreshToken);
			throw new UnauthorizedException("Refresh token expired");
		}

		User user = refreshToken.getUser();

		var roles = user.getRoles().stream()
				.map(Role::getName)
				.collect(Collectors.toList());

		String accessToken = jwtUtils.generateAccessToken(user.getId(), roles);
		return new AuthResponse(accessToken, refreshToken.getToken());
	}

	@Transactional
	public void changePassword(Long userId, String newPassword) {
		User user = userService.findEntityById(userId);

		user.setPassword(passwordEncoder.encode(newPassword));
		userService.createUser(user);
	}


	public void revoke(Long userId) {
		refreshTokenRepository.deleteByUserId(userId);
	}
}