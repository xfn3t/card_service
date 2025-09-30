package ru.em.cardservice.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import ru.em.cardservice.entity.user.User;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
	Optional<User> findByEmail(String email);

	@Modifying
	@Query("UPDATE User u SET u.deleted = true WHERE u.id = ?1")
	void softDeleteById(Long id);

	@Modifying
	@Query("UPDATE User u SET u.deleted = true WHERE u.email = ?1")
	void softDeleteByEmail(String email);


	Optional<User> findByEmailAndDeletedFalse(String email);

	Optional<User> findByIdAndDeletedFalse(Long userId);

	Page<User> findAllByDeletedFalse(Pageable pageable);

	Page<User> findAllByDeleted(boolean deleted, Pageable pageable);
}