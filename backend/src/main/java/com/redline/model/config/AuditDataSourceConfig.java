package com.redline.model.config;

import javax.sql.DataSource;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

import com.zaxxer.hikari.HikariDataSource;

/**
 * Segona connexio: audit_db amb el compte audit_w.
 * Sense JPA: nomes un JdbcTemplate per fer INSERT parametritzats a audit_log.
 * El compte audit_w nomes te permis d'INSERT, aixi l'aplicacio no pot llegir ni esborrar el registre.
 */
@Configuration
public class AuditDataSourceConfig {

	@Bean
	public DataSource auditDataSource(
			@Value("${redline.audit.datasource.url}") String url,
			@Value("${redline.audit.datasource.username}") String username,
			@Value("${redline.audit.datasource.password}") String password) {
		HikariDataSource dataSource = new HikariDataSource();
		dataSource.setPoolName("audit-db");
		dataSource.setJdbcUrl(url);
		dataSource.setUsername(username);
		dataSource.setPassword(password);
		dataSource.setMaximumPoolSize(3);
		return dataSource;
	}

	@Bean
	public JdbcTemplate auditJdbcTemplate(@Qualifier("auditDataSource") DataSource auditDataSource) {
		return new JdbcTemplate(auditDataSource);
	}
}
