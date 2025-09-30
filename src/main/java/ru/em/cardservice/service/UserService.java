package ru.em.cardservice.service;

import jakarta.transaction.Transactional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import ru.em.cardservice.dto.user.request.UserCreateRequest;
import ru.em.cardservice.dto.user.request.UserUpdateRequest;
import ru.em.cardservice.dto.user.response.UserResponse;
import ru.em.cardservice.entity.user.Role;
import ru.em.cardservice.exception.AlreadyExistsException;
import ru.em.cardservice.exception.NotFoundException;
import ru.em.cardservice.exception.UnauthorizedException;
import ru.em.cardservice.repository.RoleRepository;
import ru.em.cardservice.repository.UserRepository;
import ru.em.cardservice.entity.user.User;
import ru.em.cardservice.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.HashSet;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class UserService {

	private final UserRepository userRepository;
	private final RoleRepository roleRepository;
	private final PasswordEncoder passwordEncoder;
	private final UserMapper userMapper;

	public UserResponse findById(Long id) {
		User user = findEntityById(id);
		return userMapper.toDto(user);
	}

	public Page<UserResponse> listAllUsers(Pageable pageable) {
		Page<User> users = listAllUserEntities(pageable);
		return users.map(userMapper::toDto);
	}

	public Page<UserResponse> listUsersByDeletedStatus(boolean deleted, Pageable pageable) {
		Page<User> users = listUserEntitiesByDeletedStatus(deleted, pageable);
		return users.map(userMapper::toDto);
	}

	public User findEntityById(Long id) {
		return userRepository.findById(id)
				.orElseThrow(() -> new NotFoundException("User not found"));
	}

	public Page<User> listAllUserEntities(Pageable pageable) {
		return userRepository.findAll(pageable);
	}

	public Page<User> listUserEntitiesByDeletedStatus(boolean deleted, Pageable pageable) {
		return userRepository.findAllByDeleted(deleted, pageable);
	}

	public User findEntityByIdAndDeletedFalse(Long userId) {
		return userRepository.findByIdAndDeletedFalse(userId)
				.orElseThrow(() -> new NotFoundException("User not found"));
	}

	public Page<User> listAllUserEntitiesByDeletedFalse(Pageable pageable) {
		return userRepository.findAllByDeletedFalse(pageable);
	}

	@Transactional
	public UserResponse createUser(UserCreateRequest userCreateRequest) {
		User user = createUserEntity(userCreateRequest);
		return userMapper.toDto(user);
	}

	@Transactional
	public void createUser(User user) {
		userRepository.save(user);
	}


	@Transactional
	public User createUserEntity(UserCreateRequest userCreateRequest) {
		if (userRepository.findByEmail(userCreateRequest.getEmail()).isPresent()) {
			throw new AlreadyExistsException("User already exists");
		}

		Set<Role> roles = new HashSet<>();
		for (String roleName : userCreateRequest.getRoles()) {
			Role role = roleRepository.findByName(roleName)
					.orElseThrow(() -> new NotFoundException("Role not found: " + roleName));
			roles.add(role);
		}

		User user = new User();
		user.setEmail(userCreateRequest.getEmail());
		user.setPassword(passwordEncoder.encode(userCreateRequest.getPassword()));
		user.setRoles(roles);

		return userRepository.save(user);
	}

	@Transactional
	public UserResponse updateUser(Long userId, UserUpdateRequest userUpdateRequest) {
		User user = updateUserEntity(userId, userUpdateRequest);
		return userMapper.toDto(user);
	}

	@Transactional
	public User updateUserEntity(Long userId, UserUpdateRequest userUpdateRequest) {
		User user = userRepository.findById(userId)
				.orElseThrow(() -> new NotFoundException("User not found"));

		if (userUpdateRequest.getEmail() != null) {
			if (!user.getEmail().equals(userUpdateRequest.getEmail()) &&
					userRepository.findByEmailAndDeletedFalse(userUpdateRequest.getEmail()).isPresent()) {
				throw new AlreadyExistsException("Email already exists");
			}
			user.setEmail(userUpdateRequest.getEmail());
		}

		if (userUpdateRequest.getPassword() != null) {
			user.setPassword(passwordEncoder.encode(userUpdateRequest.getPassword()));
		}

		if (userUpdateRequest.getRoles() != null) {
			Set<Role> roles = new HashSet<>();
			for (String roleName : userUpdateRequest.getRoles()) {
				Role role = roleRepository.findByName(roleName)
						.orElseThrow(() -> new NotFoundException("Role not found: " + roleName));
				roles.add(role);
			}
			user.setRoles(roles);
		}

		return userRepository.save(user);
	}

	@Transactional
	public void softDeleteUser(Long userId) {
		userRepository.softDeleteById(userId);
	}

	public User findByEmail(String email) {
		return userRepository.findByEmailAndDeletedFalse(email)
				.orElseThrow(() -> new UnauthorizedException("Invalid credentials"));
	}

	public User findEntityByEmail(String email) {
		return userRepository.findByEmail(email)
				.orElseThrow(() -> new NotFoundException("User not found"));
	}
}