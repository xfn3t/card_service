package ru.em.cardservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.em.cardservice.entity.security.RefreshToken;
import java.util.Optional;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {
	Optional<RefreshToken> findByToken(String token);
	void deleteByUserId(Long userId);
}