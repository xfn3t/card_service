package ru.em.cardservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.em.cardservice.entity.error.ErrorLog;

public interface ErrorLogRepository extends JpaRepository<ErrorLog, Long> {}