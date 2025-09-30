package ru.em.cardservice.dto.auth.request;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class RefreshRequest {
	private String refreshToken;
}