package com.redline.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfFilter;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;

import com.redline.model.audit.AuditResult;
import com.redline.model.audit.AuditService;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    // El login el fem nosaltres al controlador, aixi que necessitem el gestor d'autenticacio.
    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) throws Exception {
        return configuration.getAuthenticationManager();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http, AuditService audit) throws Exception {
        http
                // CSRF actiu: el servidor posa la cookie XSRF-TOKEN i React la torna a la capcalera X-XSRF-TOKEN.
                .csrf(csrf -> csrf
                        .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
                        .csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler()))
                .addFilterAfter(new CsrfCookieFilter(), CsrfFilter.class)
                // Per defecte tot exigeix sessio. Nomes el login, el token de prova i els fitxers estatics
                // de la web (la build de React) son oberts: sense ells no es podria carregar la pantalla de login.
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/auth/login", "/api/csrf").permitAll()
                        .requestMatchers(HttpMethod.GET, "/", "/index.html", "/assets/**", "/favicon.svg").permitAll()
                        .anyRequest().authenticated())
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .logout(logout -> logout
                        .logoutUrl("/api/auth/logout")
                        // S'executa abans de buidar la sessio, quan encara sabem qui surt.
                        .addLogoutHandler((request, response, authentication) -> {
                            Long userId = AuditActor.currentUserId();
                            if (userId != null) {
                                audit.log("LOGOUT", AuditResult.OK, userId, null, null, null);
                            }
                        })
                        .logoutSuccessHandler(new HttpStatusReturningLogoutSuccessHandler(HttpStatus.NO_CONTENT))
                        .deleteCookies("JSESSIONID"))
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint((request, response, ex) ->
                                JsonErrors.write(response, 401, "UNAUTHORIZED", "Cal iniciar sessió"))
                        // Aqui arriben els 403 dels filtres, inclosa una peticio sense token CSRF.
                        .accessDeniedHandler((request, response, ex) -> {
                            audit.log("ACCESS_DENIED", AuditResult.DENIED, AuditActor.currentUserId(), null, null,
                                    request.getMethod() + " " + request.getRequestURI());
                            JsonErrors.write(response, 403, "FORBIDDEN", "No tens permís");
                        }));
        return http.build();
    }
}
