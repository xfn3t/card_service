package ru.em.cardservice.security;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.test.context.support.WithSecurityContextFactory;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

public class WithMockCustomUserSecurityContextFactory implements WithSecurityContextFactory<WithMockCustomUser> {

	@Override
	public SecurityContext createSecurityContext(WithMockCustomUser customUser) {
		SecurityContext context = SecurityContextHolder.createEmptyContext();

		List<GrantedAuthority> authorities = Arrays.stream(customUser.roles())
				.map(role -> new SimpleGrantedAuthority("ROLE_" + role))
				.collect(Collectors.toList());

		// Теперь используем правильный конструктор
		UserDetailsImpl principal = new UserDetailsImpl(
				customUser.userId(),
				customUser.username(),
				"password",
				authorities
		);

		Authentication auth = new UsernamePasswordAuthenticationToken(principal, "password", authorities);
		context.setAuthentication(auth);
		return context;
	}
}