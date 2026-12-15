package com.redline.model.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.redline.model.entity.Organization;
import com.redline.model.entity.OrganizationType;
import com.redline.model.entity.User;
import com.redline.model.entity.UserRole;
import com.redline.model.repository.OrganizationRepository;
import com.redline.model.repository.UserRepository;

/**
 * Dades de mostra per desenvolupar. Nomes s'executa amb el perfil "dev".
 * La contrasenya dels comptes ve de la variable d'entorn REDLINE_SEED_PASSWORD
 * i es desa nomes com a hash BCrypt. Mai s'escriu a cap log ni fitxer.
 */
@Component
@Profile("dev")
public class DevDataSeeder implements CommandLineRunner {

	private static final Logger log = LoggerFactory.getLogger(DevDataSeeder.class);

	private final OrganizationRepository organizationRepository;
	private final UserRepository userRepository;
	private final String seedPassword;
	private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

	public DevDataSeeder(OrganizationRepository organizationRepository, UserRepository userRepository,
			@Value("${REDLINE_SEED_PASSWORD:}") String seedPassword) {
		this.organizationRepository = organizationRepository;
		this.userRepository = userRepository;
		this.seedPassword = seedPassword;
	}

	@Override
	@Transactional
	public void run(String... args) {
		if (seedPassword == null || seedPassword.isBlank()) {
			throw new IllegalStateException(
					"Falta la variable d'entorn REDLINE_SEED_PASSWORD. "
							+ "Posa-la a la configuracio d'execucio (Environment variables) i torna a arrencar.");
		}

		if (organizationRepository.count() > 0 || userRepository.count() > 0) {
			log.info("Dades de mostra: la base ja te dades, no es crea res.");
			return;
		}

		Organization consultora = organizationRepository.save(new Organization("Consultora", OrganizationType.CONSULTORA));
		Organization empresaA = organizationRepository.save(new Organization("Empresa A", OrganizationType.CLIENT));
		Organization empresaB = organizationRepository.save(new Organization("Empresa B", OrganizationType.CLIENT));

		createUser(empresaA, "client@redline.test", UserRole.CLIENT);
		createUser(empresaB, "client2@redline.test", UserRole.CLIENT);
		createUser(consultora, "auditor@redline.test", UserRole.AUDITOR);
		createUser(consultora, "admin@redline.test", UserRole.ADMIN);

		log.info("Dades de mostra creades: 3 organitzacions i 4 usuaris.");
	}

	private void createUser(Organization organization, String email, UserRole role) {
		// Cada hash BCrypt porta la seva propia sal, encara que la contrasenya sigui la mateixa.
		userRepository.save(new User(organization, email, passwordEncoder.encode(seedPassword), role));
		log.info("Usuari de mostra creat: {} ({})", email, role);
	}
}
