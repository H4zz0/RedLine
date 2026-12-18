package com.redline.model.audit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import com.redline.auth.AuthController;
import com.redline.auth.LoginRequest;
import com.redline.error.GlobalExceptionHandler;
import com.redline.security.AppUserDetails;
import com.redline.user.UserAccount;

/**
 * Comprova que el registre d'auditoria no guarda mai contrasenyes, tokens ni cossos de peticions,
 * en els punts on la peticio porta dades sensibles: el login i els accessos denegats.
 */
class AuditNoSecretsTest {

	private static final String EMAIL = "client@redline.test";
	private static final String PASSWORD = "Contrasenya-de-prova-123";

	private AuditService audit;
	private AuthenticationManager authenticationManager;
	private AuthController authController;

	@BeforeEach
	void setUp() {
		audit = mock(AuditService.class);
		authenticationManager = mock(AuthenticationManager.class);
		authController = new AuthController(authenticationManager, audit);
	}

	@AfterEach
	void clearContext() {
		SecurityContextHolder.clearContext();
	}

	@Test
	void loginFallitNomesGuardaLaIp() {
		when(authenticationManager.authenticate(any())).thenThrow(new BadCredentialsException("bad"));
		MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/auth/login");
		request.setRemoteAddr("203.0.113.7");

		assertThatThrownBy(() -> authController.login(new LoginRequest(EMAIL, PASSWORD), request,
				new MockHttpServletResponse())).isInstanceOf(BadCredentialsException.class);

		String detail = capturedDetail("LOGIN", AuditResult.FAIL);
		assertThat(detail).isEqualTo("ip 203.0.113.7");
		assertThat(detail).doesNotContain(PASSWORD).doesNotContain(EMAIL);
	}

	@Test
	void loginCorrecteNoGuardaDetall() {
		AppUserDetails user = new AppUserDetails(
				new UserAccount(5L, EMAIL, "$2a$10$hash", "CLIENT", 2L, "Empresa A"));
		when(authenticationManager.authenticate(any()))
				.thenReturn(UsernamePasswordAuthenticationToken.authenticated(user, null, user.getAuthorities()));

		authController.login(new LoginRequest(EMAIL, PASSWORD), new MockHttpServletRequest("POST", "/api/auth/login"),
				new MockHttpServletResponse());

		verify(audit).log("LOGIN", AuditResult.OK, 5L, null, null, null);
	}

	@Test
	void accesDenegatNoGuardaElsParametresDeLUrl() {
		MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/engagements/1");
		request.setQueryString("token=valor-secret");
		request.setContent("{\"password\":\"valor-secret\"}".getBytes());

		new GlobalExceptionHandler(audit).sensepermis(new AccessDeniedException("x"), request);

		String detail = capturedDetail("ACCESS_DENIED", AuditResult.DENIED);
		assertThat(detail).isEqualTo("GET /api/engagements/1");
		assertThat(detail).doesNotContain("valor-secret");
	}

	private String capturedDetail(String action, AuditResult result) {
		ArgumentCaptor<String> detail = ArgumentCaptor.forClass(String.class);
		verify(audit).log(eq(action), eq(result), any(), isNull(), isNull(), detail.capture());
		return detail.getValue();
	}
}
