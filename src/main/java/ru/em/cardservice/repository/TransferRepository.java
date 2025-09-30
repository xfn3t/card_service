package ru.em.cardservice.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.em.cardservice.entity.transfer.Transfer;
import java.util.List;

public interface TransferRepository extends JpaRepository<Transfer, Long> {
	Page<Transfer> findByFromCardIdInOrToCardIdIn(List<Long> fromCardIds, List<Long> toCardIds, Pageable pageable);
}