package ru.em.cardservice.entity.error;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;

@Entity
@Table(name = "error_logs")
@Getter
@Setter
public class ErrorLog {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "error_message")
	private String errorMessage;

	@Column(name = "trace_id")
	private String traceId;


	@Column(name = "stack_trace", columnDefinition = "TEXT")
	private String stackTrace;

	@CreationTimestamp
	@Column(name = "created_at", updatable = false)
	private Instant createdAt;

	private String path;
}