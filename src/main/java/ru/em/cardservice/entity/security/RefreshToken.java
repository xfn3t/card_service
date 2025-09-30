package ru.em.cardservice.entity.security;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import ru.em.cardservice.entity.user.User;

import java.time.Instant;

@Entity
@Table(name = "refresh_tokens")
@Getter
@Setter
public class RefreshToken {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, length = 512)
	private String token;

	@ManyToOne
	@JoinColumn(name = "user_id", nullable = false)
	private User user;

	@Column(name = "expiry")
	private Instant expiry;
}