package com.redline.model.config;

import java.time.LocalDate;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.redline.model.entity.Comment;
import com.redline.model.entity.Engagement;
import com.redline.model.entity.EngagementStatus;
import com.redline.model.entity.Organization;
import com.redline.model.entity.OrganizationType;
import com.redline.model.entity.Severity;
import com.redline.model.entity.User;
import com.redline.model.entity.UserRole;
import com.redline.model.entity.Vulnerability;
import com.redline.model.repository.CommentRepository;
import com.redline.model.repository.EngagementRepository;
import com.redline.model.repository.OrganizationRepository;
import com.redline.model.repository.UserRepository;
import com.redline.model.repository.VulnerabilityRepository;

/**
 * Dades de mostra per desenvolupar. Nomes s'executa amb el perfil "dev".
 * La contrasenya dels comptes ve de la variable d'entorn REDLINE_SEED_PASSWORD
 * i es desa nomes com a hash BCrypt. Mai s'escriu a cap log ni fitxer.
 *
 * Cada bloc nomes es crea si la seva taula es buida, aixi es pot tornar a arrencar sense duplicar res.
 */
@Component
@Profile("dev")
public class DevDataSeeder implements CommandLineRunner {

	private static final Logger log = LoggerFactory.getLogger(DevDataSeeder.class);

	static final String CLIENT_A = "client@redline.test";
	static final String CLIENT_B = "client2@redline.test";
	static final String AUDITOR = "auditor@redline.test";
	static final String ADMIN = "admin@redline.test";

	private final OrganizationRepository organizationRepository;
	private final UserRepository userRepository;
	private final EngagementRepository engagementRepository;
	private final VulnerabilityRepository vulnerabilityRepository;
	private final CommentRepository commentRepository;
	private final String seedPassword;
	private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

	public DevDataSeeder(OrganizationRepository organizationRepository, UserRepository userRepository,
			EngagementRepository engagementRepository, VulnerabilityRepository vulnerabilityRepository,
			CommentRepository commentRepository, @Value("${REDLINE_SEED_PASSWORD:}") String seedPassword) {
		this.organizationRepository = organizationRepository;
		this.userRepository = userRepository;
		this.engagementRepository = engagementRepository;
		this.vulnerabilityRepository = vulnerabilityRepository;
		this.commentRepository = commentRepository;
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
		seedOrganizationsAndUsers();
		seedEngagements();
	}

	private void seedOrganizationsAndUsers() {
		if (organizationRepository.count() > 0 || userRepository.count() > 0) {
			log.info("Dades de mostra: ja hi ha organitzacions i usuaris, no es creen.");
			return;
		}

		Organization consultora = organizationRepository.save(new Organization("Consultora", OrganizationType.CONSULTORA));
		Organization empresaA = organizationRepository.save(new Organization("Empresa A", OrganizationType.CLIENT));
		Organization empresaB = organizationRepository.save(new Organization("Empresa B", OrganizationType.CLIENT));

		createUser(empresaA, CLIENT_A, UserRole.CLIENT);
		createUser(empresaB, CLIENT_B, UserRole.CLIENT);
		createUser(consultora, AUDITOR, UserRole.AUDITOR);
		createUser(consultora, ADMIN, UserRole.ADMIN);

		log.info("Dades de mostra creades: 3 organitzacions i 4 usuaris.");
	}

	private void createUser(Organization organization, String email, UserRole role) {
		// Cada hash BCrypt porta la seva propia sal, encara que la contrasenya sigui la mateixa.
		userRepository.save(new User(organization, email, passwordEncoder.encode(seedPassword), role));
		log.info("Usuari de mostra creat: {} ({})", email, role);
	}

	/**
	 * Dos encarrecs per provar els permisos:
	 * el d'Empresa A te l'auditor assignat (E06) i el d'Empresa B no en te cap.
	 * Aixi un client nomes veu el de la seva organitzacio (E04) i l'auditor nomes el seu.
	 */
	private void seedEngagements() {
		if (engagementRepository.count() > 0) {
			log.info("Dades de mostra: ja hi ha encarrecs, no es creen.");
			return;
		}

		User clientA = userRepository.findByEmail(CLIENT_A).orElse(null);
		User clientB = userRepository.findByEmail(CLIENT_B).orElse(null);
		User auditor = userRepository.findByEmail(AUDITOR).orElse(null);
		if (clientA == null || clientB == null || auditor == null) {
			log.warn("Dades de mostra: falten usuaris de mostra, no es creen encarrecs.");
			return;
		}

		Engagement engagementA = new Engagement(clientA.getOrganization(), clientA, "Aplicacio web",
				"Portal de clients (app.empresa-a.test)", LocalDate.of(2027, 1, 11), LocalDate.of(2027, 1, 22));
		engagementA.setStatus(EngagementStatus.EN_EXECUCIO);
		engagementA.addAuditor(auditor);
		engagementRepository.save(engagementA);

		Engagement engagementB = new Engagement(clientB.getOrganization(), clientB, "Xarxa interna",
				"Servidors de l'oficina central", null, null);
		engagementRepository.save(engagementB);

		vulnerabilityRepository.save(new Vulnerability(engagementA, auditor,
				"El formulari d'inici de sessio no limita els intents.", Severity.MITJANA,
				"app.empresa-a.test/login", "Limitar els intents per compte i per adreca IP."));

		commentRepository.save(new Comment(engagementA, clientA, "Podeu comencar dilluns a les 9h?"));

		log.info("Dades de mostra creades: 2 encarrecs, 1 vulnerabilitat i 1 comentari.");
	}
}
