package ru.em.cardservice.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import ru.em.cardservice.entity.user.Role;
import ru.em.cardservice.entity.user.User;
import ru.em.cardservice.dto.user.response.UserResponse;

import java.util.Set;
import java.util.stream.Collectors;

@Mapper(componentModel = "spring")
public interface UserMapper {
	default UserResponse toDto(User user) {
		return new UserResponse(
				user.getId(),
				user.getEmail(),
				user.getRoles().stream()
						.map(Role::getName)
						.collect(Collectors.toSet())
		);
	}

	@Mapping(target = "password", ignore = true)
	@Mapping(target = "roles", expression = "java(mapRoles(userResponse.getRoles()))")
	User toEntity(UserResponse userResponse);

	default Set<Role> mapRoles(Set<String> roleNames) {
		return roleNames.stream()
				.map(roleName -> {
					Role role = new Role();
					role.setName(roleName);
					return role;
				})
				.collect(Collectors.toSet());
	}
}