package com.redline.model.audit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.slf4j.MDC;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Proves de l'AuditService sense base de dades: es comprova que l'INSERT es parametritzat
 * i que les dades que hi arriben son les correctes.
 */
class AuditServiceTest {

	private JdbcTemplate jdbc;
	private AuditService audit;

	@BeforeEach
	void setUp() {
		jdbc = mock(JdbcTemplate.class);
		audit = new AuditService(jdbc);
		MDC.clear();
	}

	@AfterEach
	void tearDown() {
		MDC.clear();
	}

	private Object[] insertedValues() {
		ArgumentCaptor<String> sql = ArgumentCaptor.forClass(String.class);
		ArgumentCaptor<Object[]> values = ArgumentCaptor.forClass(Object[].class);
		verify(jdbc).update(sql.capture(), values.capture(), any(int[].class));
		// Parametritzat: la SQL nomes porta ?, mai les dades.
		assertThat(sql.getValue()).startsWith("INSERT INTO audit_log").contains("VALUES (?, ?, ?, ?, ?, ?, ?)");
		return values.getValue();
	}

	@Test
	void desaTotsElsCampsAmbElRequestIdDelMdc() {
		UUID requestId = UUID.randomUUID();
		MDC.put(AuditService.MDC_REQUEST_ID, requestId.toString());

		audit.log("LOGIN", AuditResult.OK, 3L, null, null, "login correcte");

		assertThat(insertedValues()).containsExactly(requestId, "LOGIN", "OK", 3L, null, null, "login correcte");
	}

	@Test
	void generaUnRequestIdSiElMdcNoEnTe() {
		audit.log("LOGIN", AuditResult.FAIL, null, null, null, null);

		assertThat(insertedValues()[0]).isInstanceOf(UUID.class);
	}

	@Test
	void noFaServirUnRequestIdQueNoSiguiUuid() {
		MDC.put(AuditService.MDC_REQUEST_ID, "no-es-un-uuid\nLINIA FALSA");

		audit.log("LOGIN", AuditResult.FAIL, null, null, null, null);

		assertThat(insertedValues()[0]).isInstanceOf(UUID.class);
	}

	@Test
	void tallaElDetallA255CaractersITreuSaltsDeLinia() {
		audit.log("FILE_DOWNLOAD", AuditResult.DENIED, 5L, 1L, 9L, "a\nb" + "x".repeat(400));

		String detail = (String) insertedValues()[6];
		assertThat(detail).hasSize(255).startsWith("a b").doesNotContain("\n");
	}

	@Test
	void unDetallBuitEsDesaComNull() {
		audit.log("LOGOUT", AuditResult.OK, 3L, null, null, "   ");

		assertThat(insertedValues()[6]).isNull();
	}

	@Test
	void rebutjaUnaAccioBuidaSenseEscriureRes() {
		assertThatThrownBy(() -> audit.log(" ", AuditResult.OK, null, null, null, null))
				.isInstanceOf(IllegalArgumentException.class);
		verify(jdbc, never()).update(anyString(), any(Object[].class), any(int[].class));
	}

	@Test
	void rebutjaUnaAccioMassaLlarga() {
		assertThatThrownBy(() -> audit.log("A".repeat(41), AuditResult.OK, null, null, null, null))
				.isInstanceOf(IllegalArgumentException.class);
	}

	@Test
	void rebutjaUnResultatNul() {
		assertThatThrownBy(() -> audit.log("LOGIN", null, null, null, null, null))
				.isInstanceOf(IllegalArgumentException.class);
		verify(jdbc, never()).update(anyString(), any(Object[].class), any(int[].class));
	}
}
