package com.redline.error;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.access.AccessDeniedException;

import com.redline.access.EngagementAccessDeniedException;
import com.redline.model.audit.AuditResult;
import com.redline.model.audit.AuditService;

/** E7: un 403 sobre un encarrec queda al registre amb l'id de l'encarrec, i la resposta continua sent generica. */
class GlobalExceptionHandlerE7Test {

	private final AuditService audit = mock(AuditService.class);
	private final GlobalExceptionHandler handler = new GlobalExceptionHandler(audit);

	@Test
	void el403DUnEncarrecGuardaLIdAlRegistre() {
		MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/engagements/6/vulnerabilities");

		var response = handler.sensepermis(new EngagementAccessDeniedException(6L), request);

		verify(audit).log(eq("ACCESS_DENIED"), eq(AuditResult.DENIED), any(), eq(6L), eq(null),
				eq("GET /api/engagements/6/vulnerabilities"));
		assertThat(response.getStatusCode().value()).isEqualTo(403);
		assertThat(response.getBody().message()).isEqualTo("No tens permís");
	}

	@Test
	void un403QueNoEsDUnEncarrecQuedaSenseId() {
		MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/engagements");

		handler.sensepermis(new AccessDeniedException("x"), request);

		verify(audit).log(eq("ACCESS_DENIED"), eq(AuditResult.DENIED), any(), eq(null), eq(null),
				eq("POST /api/engagements"));
	}
}
