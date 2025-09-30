package ru.em.cardservice.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import ru.em.cardservice.dto.user.response.AdminCardResponse;
import ru.em.cardservice.entity.card.Card;
import ru.em.cardservice.dto.card.response.CardResponse;
import ru.em.cardservice.util.PanCryptoService;

import java.util.Base64;

@Mapper(componentModel = "spring")
public interface CardMapper {

	@Mapping(target = "status", source = "status.name")
	@Mapping(target = "maskedPan", ignore = true)
	CardResponse toDto(Card card);

	@Mapping(target = "status", source = "status.name")
	@Mapping(target = "ownerId", source = "owner.id")
	@Mapping(target = "ownerEmail", source = "owner.email")
	AdminCardResponse toAdminDto(Card card);

	default String map(byte[] value) {
		if (value == null) {
			return null;
		}
		return Base64.getEncoder().encodeToString(value);
	}

	default CardResponse toDtoWithMaskedPan(Card card, PanCryptoService panCryptoService) {
		CardResponse dto = toDto(card);
		String decryptedPan = panCryptoService.decrypt(card.getPanEncrypted());
		dto.setMaskedPan(panCryptoService.mask(decryptedPan));
		return dto;
	}

	default AdminCardResponse toAdminDtoWithMaskedPan(Card card, PanCryptoService panCryptoService) {
		AdminCardResponse dto = toAdminDto(card);
		String decryptedPan = panCryptoService.decrypt(card.getPanEncrypted());
		dto.setPanEncrypted(panCryptoService.mask(decryptedPan));
		return dto;
	}
}

