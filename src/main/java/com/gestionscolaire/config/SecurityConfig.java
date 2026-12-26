package com.gestionscolaire.config;

import com.gestionscolaire.service.ComptePrincipal;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;

import java.io.IOException;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .headers(entetes -> entetes
                        .contentSecurityPolicy(csp -> csp.policyDirectives(
                                "default-src 'self'; base-uri 'self'; object-src 'none'; "
                                        + "frame-ancestors 'none'; form-action 'self'; script-src 'self'; "
                                        + "style-src 'self' 'unsafe-inline'; img-src 'self' data:; "
                                        + "font-src 'self'; connect-src 'self'"))
                        .referrerPolicy(referrer -> referrer.policy(
                                ReferrerPolicyHeaderWriter.ReferrerPolicy.NO_REFERRER))
                        .permissionsPolicy(permissions -> permissions.policy(
                                "camera=(), microphone=(), geolocation=()")))
                .authorizeHttpRequests(autorisations -> autorisations
                        .requestMatchers("/css/**", "/js/**", "/fonts/**", "/vendor/**", "/favicon.svg").permitAll()
                        .requestMatchers("/login", "/error").permitAll()
                        .requestMatchers("/admin", "/admin/**").hasRole("ADMIN")
                        .requestMatchers("/enseignant", "/enseignant/**").hasRole("ENSEIGNANT")
                        .requestMatchers("/eleve", "/eleve/**").hasRole("ELEVE")
                        .requestMatchers("/parent", "/parent/**").hasRole("PARENT")
                        .anyRequest().authenticated())
                .formLogin(connexion -> connexion
                        .loginPage("/login")
                        .loginProcessingUrl("/login")
                        .usernameParameter("email")
                        .passwordParameter("password")
                        .successHandler((requete, reponse, authentification) -> redirigerApresConnexion(requete, reponse, authentification))
                        .failureUrl("/login?error")
                        .permitAll())
                .logout(deconnexion -> deconnexion
                        .logoutUrl("/deconnexion")
                        .logoutSuccessUrl("/login")
                        .invalidateHttpSession(true)
                        .deleteCookies("JSESSIONID")
                        .permitAll());
        return http.build();
    }

    private void redirigerApresConnexion(HttpServletRequest requete,
                                         HttpServletResponse reponse,
                                         Authentication authentification) throws IOException {
        if (authentification.getPrincipal() instanceof ComptePrincipal compte) {
            reponse.sendRedirect(requete.getContextPath() + compte.getRole().getAccueil());
            return;
        }
        reponse.sendRedirect(requete.getContextPath() + "/login");
    }
}
