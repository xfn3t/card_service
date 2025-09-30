package ru.em.cardservice.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import ru.em.cardservice.dto.transfer.request.TransferRequest;
import ru.em.cardservice.dto.transfer.response.TransferResponse;
import ru.em.cardservice.security.WithMockCustomUser;
import ru.em.cardservice.service.TransferService;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@Testcontainers
@SpringBootTest
@AutoConfigureMockMvc
class TransferControllerTest {

	@Container
	static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:15-alpine")
			.withDatabaseName("testdb")
			.withUsername("test")
			.withPassword("test");

	@DynamicPropertySource
	static void configureProperties(DynamicPropertyRegistry registry) {
		registry.add("spring.datasource.url", postgres::getJdbcUrl);
		registry.add("spring.datasource.username", postgres::getUsername);
		registry.add("spring.datasource.password", postgres::getPassword);
	}

	@Autowired
	private MockMvc mockMvc;

	@MockBean
	private TransferService transferService;

	@Test
	@WithMockCustomUser(userId = 1L, username = "testuser", roles = {"USER"})
	void transferShouldReturnTransferResponse() throws Exception {
		// Arrange
		TransferRequest request = new TransferRequest();
		request.setFromCardId(1L);
		request.setToCardId(2L);
		request.setAmount(BigDecimal.valueOf(100.00));

		TransferResponse response = new TransferResponse(
				1L, 1L, 2L, BigDecimal.valueOf(100.00), Instant.now()
		);

		when(transferService.transfer(eq(1L), any(TransferRequest.class)))
				.thenReturn(response);

		String requestJson = """
            {
                "fromCardId": 1,
                "toCardId": 2,
                "amount": 100.00
            }
            """;

		// Act & Assert
		mockMvc.perform(post("/api/transfers")
						.contentType(MediaType.APPLICATION_JSON)
						.content(requestJson))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(1))
				.andExpect(jsonPath("$.fromCardId").value(1))
				.andExpect(jsonPath("$.toCardId").value(2))
				.andExpect(jsonPath("$.amount").value(100.00));
	}

	@Test
	@WithMockCustomUser(userId = 1L, username = "testuser", roles = {"USER"})
	void getUserTransfersShouldReturnPage() throws Exception {
		// Arrange
		TransferResponse transferResponse = new TransferResponse(
				1L, 1L, 2L, BigDecimal.valueOf(100.00), Instant.now()
		);
		Page<TransferResponse> page = new PageImpl<>(List.of(transferResponse));

		when(transferService.getUserTransfers(eq(1L), any(PageRequest.class)))
				.thenReturn(page);

		// Act & Assert
		mockMvc.perform(get("/api/transfers")
						.param("page", "0")
						.param("size", "10"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content[0].id").value(1))
				.andExpect(jsonPath("$.content[0].fromCardId").value(1))
				.andExpect(jsonPath("$.content[0].toCardId").value(2))
				.andExpect(jsonPath("$.content[0].amount").value(100.00));
	}

	@Test
	@WithMockCustomUser(userId = 1L, username = "testuser", roles = {"USER"})
	void getUserTransfersWithDefaultPaginationShouldSuccess() throws Exception {
		// Arrange
		Page<TransferResponse> page = new PageImpl<>(List.of());

		when(transferService.getUserTransfers(eq(1L), any(PageRequest.class)))
				.thenReturn(page);

		// Act & Assert
		mockMvc.perform(get("/api/transfers"))
				.andExpect(status().isOk());
	}

	@Test
	void transferWithoutAuthenticationShouldReturnForbidden() throws Exception {
		// Arrange
		String requestJson = """
            {
                "fromCardId": 1,
                "toCardId": 2,
                "amount": 100.00
            }
            """;

		// Act & Assert
		mockMvc.perform(post("/api/transfers")
						.contentType(MediaType.APPLICATION_JSON)
						.content(requestJson))
				.andExpect(status().isForbidden()); // Изменили на 403
	}

	@Test
	void getUserTransfersWithoutAuthenticationShouldReturnForbidden() throws Exception {
		// Act & Assert
		mockMvc.perform(get("/api/transfers"))
				.andExpect(status().isForbidden()); // Изменили на 403
	}

	@Test
	@WithMockCustomUser(userId = 1L, username = "testuser", roles = {"USER"})
	void transferWithInvalidRequestShouldReturnBadRequest() throws Exception {
		// Arrange
		String invalidRequestJson = """
            {
                "fromCardId": null,
                "toCardId": 2,
                "amount": -100.00
            }
            """;

		// Act & Assert
		mockMvc.perform(post("/api/transfers")
						.contentType(MediaType.APPLICATION_JSON)
						.content(invalidRequestJson))
				.andExpect(status().isBadRequest());
	}

	@Test
	@WithMockCustomUser(userId = 1L, username = "testuser", roles = {"USER"})
	void transferWithSameCardShouldReturnBadRequest() throws Exception {
		// Arrange
		String invalidRequestJson = """
            {
                "fromCardId": 1,
                "toCardId": 1,
                "amount": 100.00
            }
            """;

		when(transferService.transfer(eq(1L), any(TransferRequest.class)))
				.thenThrow(new ru.em.cardservice.exception.InvalidOperationException("Cannot transfer to the same card"));

		// Act & Assert
		mockMvc.perform(post("/api/transfers")
						.contentType(MediaType.APPLICATION_JSON)
						.content(invalidRequestJson))
				.andExpect(status().isBadRequest());
	}
}