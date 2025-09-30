package ru.em.cardservice.security;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import ru.em.cardservice.entity.security.RefreshToken;
import ru.em.cardservice.entity.user.User;
import ru.em.cardservice.repository.RefreshTokenRepository;

import java.security.Key;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class JwtUtils {

	@Value("${app.jwt.secret}")
	private String jwtSecret;

	@Value("${app.jwt.access-exp-ms}")
	private long accessExpMs;

	@Value("${app.jwt.refresh-exp-ms}")
	private long refreshExpiry;

	private final RefreshTokenRepository refreshTokenRepository;

	public String generateAccessToken(Long userId, List<String> roles){
		Instant now = Instant.now();
		Key key = Keys.hmacShaKeyFor(jwtSecret.getBytes());
		return Jwts.builder()
				.setSubject(String.valueOf(userId))
				.claim("roles", roles)
				.setIssuedAt(Date.from(now))
				.setExpiration(Date.from(now.plusMillis(accessExpMs)))
				.signWith(key)
				.compact();
	}

	public boolean validate(String token){
		try {
			Jwts.parserBuilder().setSigningKey(Keys.hmacShaKeyFor(jwtSecret.getBytes())).build().parseClaimsJws(token);
			return true;
		} catch (JwtException exception) {
			return false;
		}
	}

	public Long getUserId(String token){
		String subject = Jwts.parserBuilder().setSigningKey(Keys.hmacShaKeyFor(jwtSecret.getBytes())).build()
				.parseClaimsJws(token).getBody().getSubject();
		return Long.parseLong(subject);
	}

	public List<String> getRoles(String token){
		@SuppressWarnings("unchecked")
		List<String> roles = (List<String>) Jwts.parserBuilder().setSigningKey(Keys.hmacShaKeyFor(jwtSecret.getBytes())).build()
				.parseClaimsJws(token).getBody().get("roles");
		return roles;
	}

	public RefreshToken createRefreshToken(User user) {
		RefreshToken refreshToken = new RefreshToken();
		refreshToken.setToken(UUID.randomUUID().toString());
		refreshToken.setUser(user);
		refreshToken.setExpiry(Instant.now().plusMillis(refreshExpiry));
		return refreshTokenRepository.save(refreshToken);
	}
}