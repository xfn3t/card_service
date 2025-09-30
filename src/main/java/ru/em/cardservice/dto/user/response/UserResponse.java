package ru.em.cardservice.dto.user.response;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Set;

@Getter
@AllArgsConstructor
public class UserResponse {
	private Long id;
	private String email;
	private Set<String> roles;
}