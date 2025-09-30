package ru.em.cardservice.security;

import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import ru.em.cardservice.repository.UserRepository;

@Service
@RequiredArgsConstructor
public class UserDetailsServiceImpl implements UserDetailsService {

	private final UserRepository userRepository;

	@Override
	public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
		return userRepository.findByEmailAndDeletedFalse(email)
				.map(UserDetailsImpl::new)
				.orElseThrow(() -> new UsernameNotFoundException("User not found with email: " + email));
	}

	public UserDetails loadUserById(Long id) throws UsernameNotFoundException {
		return userRepository.findByIdAndDeletedFalse(id)
				.map(UserDetailsImpl::new)
				.orElseThrow(() -> new UsernameNotFoundException("User not found with id: " + id));
	}
}