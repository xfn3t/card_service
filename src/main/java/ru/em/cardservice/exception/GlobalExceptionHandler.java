package ru.em.cardservice.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.*;
import ru.em.cardservice.repository.ErrorLogRepository;
import ru.em.cardservice.entity.error.ErrorLog;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.net.URI;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@RestControllerAdvice
@RequiredArgsConstructor
public class GlobalExceptionHandler {

	private static final Logger logger = LoggerFactory.getLogger(GlobalExceptionHandler.class);
	private final ErrorLogRepository errorLogRepository;

	@ExceptionHandler(AlreadyExistsException.class)
	public ProblemDetail handleAlreadyExistsException(AlreadyExistsException ex, HttpServletRequest request) {
		return createProblemDetail(HttpStatus.CONFLICT, ex, request, "/errors/already-exists");
	}

	@ExceptionHandler(NotFoundException.class)
	public ProblemDetail handleNotFoundException(NotFoundException ex, HttpServletRequest request) {
		return createProblemDetail(HttpStatus.NOT_FOUND, ex, request, "/errors/not-found");
	}

	@ExceptionHandler(InvalidOperationException.class)
	public ProblemDetail handleInvalidOperationException(InvalidOperationException ex, HttpServletRequest request) {
		return createProblemDetail(HttpStatus.BAD_REQUEST, ex, request, "/errors/invalid-operation");
	}

	@ExceptionHandler(UnauthorizedException.class)
	public ProblemDetail handleUnauthorizedException(UnauthorizedException ex, HttpServletRequest request) {
		return createProblemDetail(HttpStatus.UNAUTHORIZED, ex, request, "/errors/unauthorized");
	}

	@ExceptionHandler(AccessDeniedException.class)
	public ProblemDetail handleAccessDeniedException(AccessDeniedException ex, HttpServletRequest request) {
		return createProblemDetail(HttpStatus.FORBIDDEN, ex, request, "/errors/access-denied");
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ProblemDetail handleValidationException(MethodArgumentNotValidException ex, HttpServletRequest request) {
		ProblemDetail problem = createProblemDetail(HttpStatus.BAD_REQUEST, ex, request, "/errors/validation");

		Map<String, String> errors = ex.getBindingResult()
				.getFieldErrors()
				.stream()
				.collect(Collectors.toMap(
						FieldError::getField,
						fieldError -> fieldError.getDefaultMessage() != null ?
								fieldError.getDefaultMessage() : "Invalid value"
				));

		problem.setProperty("errors", errors);
		return problem;
	}

	@ExceptionHandler(Exception.class)
	public ProblemDetail handleException(Exception ex, HttpServletRequest request) {
		return createProblemDetail(HttpStatus.INTERNAL_SERVER_ERROR, ex, request, "/errors/server-error");
	}

	private ProblemDetail createProblemDetail(HttpStatus status, Exception ex,
											  HttpServletRequest request, String errorType) {
		String traceId = UUID.randomUUID().toString();

		if (status.is5xxServerError()) {
			logger.error("Server error [{}] at {}: {}", traceId, request.getRequestURI(), ex.getMessage(), ex);
			logErrorToDatabase(traceId, ex, request);
		} else if (status.is4xxClientError()) {
			logger.warn("Client error [{}] at {}: {}", traceId, request.getRequestURI(), ex.getMessage());
		} else {
			logger.info("Other error [{}] at {}: {}", traceId, request.getRequestURI(), ex.getMessage());
		}

		ProblemDetail problem = ProblemDetail.forStatus(status);
		problem.setType(URI.create(errorType));
		problem.setTitle(getExceptionMessage(ex));
		problem.setProperty("traceId", traceId);
		problem.setProperty("timestamp", Instant.now());
		problem.setProperty("path", request.getRequestURI());

		return problem;
	}

	private void logErrorToDatabase(String traceId, Exception ex, HttpServletRequest request) {
		try {
			ErrorLog errorLog = new ErrorLog();
			errorLog.setTraceId(traceId);
			errorLog.setErrorMessage(ex.getMessage());
			errorLog.setPath(request.getRequestURI());

			StringWriter sw = new StringWriter();
			PrintWriter pw = new PrintWriter(sw);
			ex.printStackTrace(pw);
			String stackTrace = sw.toString();

			errorLog.setStackTrace(stackTrace);
			errorLogRepository.save(errorLog);
		} catch (Exception logEx) {
			logger.error("Failed to save error log: {}", logEx.getMessage(), logEx);
		}
	}

	private String getExceptionMessage(Exception ex) {
		return ex.getMessage() != null ? ex.getMessage() : "Unexpected error occurred";
	}
}