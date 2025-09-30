package ru.em.cardservice.dto.global.param;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

@Getter
@Setter
public class PaginationRequest {
	@Min(value = 0, message = "Offset must be greater than or equal to 0")
	@Schema(defaultValue = "0")
	private int offset = 0;

	@Min(value = 1, message = "Limit must be greater than 0")
	@Schema(defaultValue = "10")
	private int limit = 10;

	@Schema(defaultValue = "id")
	private String sortBy = "id";

	@Schema(defaultValue = "ASC")
	private Sort.Direction sortDirection = Sort.Direction.ASC;

	public Pageable toPageable() {
		Sort sort = Sort.by(sortDirection, sortBy);
		int page = (offset == 0) ? 0 : offset / limit;
		return org.springframework.data.domain.PageRequest.of(page, limit, sort);
	}
}