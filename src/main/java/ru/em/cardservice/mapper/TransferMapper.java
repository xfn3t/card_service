package ru.em.cardservice.mapper;

import org.mapstruct.Mapper;
import ru.em.cardservice.entity.transfer.Transfer;
import ru.em.cardservice.dto.transfer.response.TransferResponse;

@Mapper(componentModel = "spring")
public interface TransferMapper {
	default TransferResponse toDto(Transfer transfer){
		return new TransferResponse(
				transfer.getId(),
				transfer.getFromCard().getId(),
				transfer.getToCard().getId(),
				transfer.getAmount(),
				transfer.getCreatedAt()
		);
	}
}