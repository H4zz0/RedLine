package com.redline.model.config;

import java.util.HashMap;
import java.util.Map;

import javax.sql.DataSource;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.orm.jpa.vendor.HibernateJpaVendorAdapter;
import org.springframework.transaction.PlatformTransactionManager;

import com.zaxxer.hikari.HikariDataSource;

import jakarta.persistence.EntityManagerFactory;

/**
 * Connexio principal: app_db amb el compte app_rw.
 * Aqui hi ha JPA (entitats i repositoris). El compte app_rw no te cap permis sobre audit_db.
 */
@Configuration
@EnableJpaRepositories(
		basePackages = "com.redline.model.repository",
		entityManagerFactoryRef = "entityManagerFactory",
		transactionManagerRef = "transactionManager")
public class AppDataSourceConfig {

	@Bean
	@Primary
	public DataSource appDataSource(
			@Value("${redline.app.datasource.url}") String url,
			@Value("${redline.app.datasource.username}") String username,
			@Value("${redline.app.datasource.password}") String password) {
		HikariDataSource dataSource = new HikariDataSource();
		dataSource.setPoolName("app-db");
		dataSource.setJdbcUrl(url);
		dataSource.setUsername(username);
		dataSource.setPassword(password);
		return dataSource;
	}

	@Bean
	@Primary
	public LocalContainerEntityManagerFactoryBean entityManagerFactory(
			@Qualifier("appDataSource") DataSource appDataSource,
			@Value("${spring.jpa.hibernate.ddl-auto:validate}") String ddlAuto) {
		LocalContainerEntityManagerFactoryBean factory = new LocalContainerEntityManagerFactoryBean();
		factory.setDataSource(appDataSource);
		factory.setPackagesToScan("com.redline.model.entity");
		factory.setJpaVendorAdapter(new HibernateJpaVendorAdapter());
		factory.setPersistenceUnitName("app");

		Map<String, Object> properties = new HashMap<>();
		// validate: Hibernate comprova que les entitats quadren amb les taules, pero no les toca mai.
		properties.put("hibernate.hbm2ddl.auto", ddlAuto);
		factory.setJpaPropertyMap(properties);
		return factory;
	}

	@Bean
	@Primary
	public PlatformTransactionManager transactionManager(
			@Qualifier("entityManagerFactory") EntityManagerFactory entityManagerFactory) {
		return new JpaTransactionManager(entityManagerFactory);
	}
}
