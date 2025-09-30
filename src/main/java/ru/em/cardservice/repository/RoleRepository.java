package ru.em.cardservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.em.cardservice.entity.user.Role;
import java.util.Optional;

public interface RoleRepository extends JpaRepository<Role, Long> {
	Optional<Role> findByName(String name);
}