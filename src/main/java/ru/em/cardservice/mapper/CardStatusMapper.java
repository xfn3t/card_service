package ru.em.cardservice.mapper;

import org.mapstruct.Mapper;
import ru.em.cardservice.dto.card.response.CardStatusResponse;
import ru.em.cardservice.entity.card.CardStatus;

@Mapper(componentModel = "spring")
public interface CardStatusMapper {
	CardStatusResponse toDto(CardStatus cardStatus);
}
