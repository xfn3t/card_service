package ru.em.cardservice.util;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import ru.em.cardservice.dto.global.param.PaginationRequest;

public class PaginationUtils {

	public static Pageable createPageable(int offset, int limit, Sort sort) {
		if (limit <= 0) limit = 10;
		int page = offset / limit;
		return PageRequest.of(page, limit, sort);
	}

	public static Pageable createPageable(int offset, int limit) {
		return createPageable(offset, limit, Sort.unsorted());
	}

	public static Pageable toPageable(PaginationRequest request) {
		if (request == null) {
			 request = new PaginationRequest();
		}
		return request.toPageable();
	}

	public static Pageable toPageable(PaginationRequest request, Pageable defaultPageable) {
		return request != null ? request.toPageable() : defaultPageable;
	}
}