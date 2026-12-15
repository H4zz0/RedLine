package com.redline.model.audit;

import java.sql.Types;
import java.util.UUID;

import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

/**
 * Escriu al registre intern (audit_db.audit_log) amb el compte audit_w.
 *
 * Regla: mai passar contrasenyes, tokens ni cossos de peticions a "detail".
 * Nomes informacio curta i descriptiva (per exemple "estat SOLICITAT -> ABAST_ACORDAT").
 */
@Service
public class AuditService {

	public static final String MDC_REQUEST_ID = "requestId";

	static final int MAX_ACTION_LENGTH = 40;
	static final int MAX_DETAIL_LENGTH = 255;

	private static final String INSERT_SQL =
			"INSERT INTO audit_log (request_id, action, result, actor_id, engagement_id, resource_id, detail) "
					+ "VALUES (?, ?, ?, ?, ?, ?, ?)";

	private static final int[] INSERT_TYPES = {
			Types.OTHER, Types.VARCHAR, Types.VARCHAR, Types.BIGINT, Types.BIGINT, Types.BIGINT, Types.VARCHAR };

	private final JdbcTemplate auditJdbcTemplate;

	public AuditService(@Qualifier("auditJdbcTemplate") JdbcTemplate auditJdbcTemplate) {
		this.auditJdbcTemplate = auditJdbcTemplate;
	}

	/**
	 * Desa una entrada al registre.
	 *
	 * @param action       accio curta en majuscules, per exemple LOGIN o ENGAGEMENT_STATUS (maxim 40 caracters)
	 * @param result       OK, FAIL o DENIED
	 * @param actorId      id de l'usuari que fa l'accio, o null si no se sap (per exemple un login fallit)
	 * @param engagementId id de l'encarrec afectat, o null
	 * @param resourceId   id del recurs afectat (fitxer, vulnerabilitat...), o null
	 * @param detail       text curt opcional; es talla a 255 caracters
	 */
	public void log(String action, AuditResult result, Long actorId, Long engagementId, Long resourceId,
			String detail) {
		if (action == null || action.isBlank()) {
			throw new IllegalArgumentException("L'accio del registre no pot ser buida");
		}
		if (action.length() > MAX_ACTION_LENGTH) {
			throw new IllegalArgumentException("L'accio del registre no pot passar de " + MAX_ACTION_LENGTH + " caracters");
		}
		if (result == null) {
			throw new IllegalArgumentException("El resultat del registre no pot ser nul");
		}

		auditJdbcTemplate.update(INSERT_SQL,
				new Object[] { currentRequestId(), action, result.name(), actorId, engagementId, resourceId,
						cleanDetail(detail) },
				INSERT_TYPES);
	}

	/** Agafa el requestId del MDC (el posa el filtre de peticions). Si no hi es o no es valid, en genera un. */
	static UUID currentRequestId() {
		String fromMdc = MDC.get(MDC_REQUEST_ID);
		if (fromMdc != null) {
			try {
				return UUID.fromString(fromMdc);
			}
			catch (IllegalArgumentException e) {
				// No es un UUID: no el fem servir.
			}
		}
		return UUID.randomUUID();
	}

	/** Treu salts de linia i caracters de control (evita falsejar linies del registre) i talla a 255. */
	static String cleanDetail(String detail) {
		if (detail == null) {
			return null;
		}
		String clean = detail.replaceAll("\\p{Cntrl}", " ").strip();
		if (clean.isEmpty()) {
			return null;
		}
		return clean.length() > MAX_DETAIL_LENGTH ? clean.substring(0, MAX_DETAIL_LENGTH) : clean;
	}
}
