package com.gestionscolaire.config;

import com.gestionscolaire.entity.Role;
import com.gestionscolaire.entity.Utilisateur;
import com.gestionscolaire.repository.UtilisateurRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Crée les 4 comptes de démonstration uniquement en profil dev.
 * Le mot de passe est lu dans .env (DEMO_PASSWORD) puis haché avec BCrypt.
 */
@Component
@Profile("dev")
@Order(1)
public class ComptesDemoInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(ComptesDemoInitializer.class);

    private final UtilisateurRepository utilisateurRepository;
    private final PasswordEncoder passwordEncoder;
    private final String motDePasseDemo;

    public ComptesDemoInitializer(UtilisateurRepository utilisateurRepository,
                                  PasswordEncoder passwordEncoder,
                                  @Value("${app.demo.mot-de-passe:}") String motDePasseDemo) {
        this.utilisateurRepository = utilisateurRepository;
        this.passwordEncoder = passwordEncoder;
        this.motDePasseDemo = motDePasseDemo;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (utilisateurRepository.count() > 0) {
            log.info("Comptes de démonstration déjà présents : initialisation ignorée");
            return;
        }
        if (motDePasseDemo == null || motDePasseDemo.isBlank()) {
            throw new IllegalStateException("DEMO_PASSWORD est obligatoire en profil dev (fichier .env)");
        }

        List<Utilisateur> comptes = List.of(
                creerCompte("n.chraibi@ibnkhaldoun.ma", "Chraibi", "Nadia", Role.ADMIN),
                creerCompte("k.alaoui@ibnkhaldoun.ma", "Alaoui", "Karim", Role.ENSEIGNANT),
                creerCompte("l.benali@ibnkhaldoun.ma", "Benali", "Lina", Role.ELEVE),
                creerCompte("k.benali@ibnkhaldoun.ma", "Benali", "Khalid", Role.PARENT)
        );
        utilisateurRepository.saveAll(comptes);
        log.info("{} comptes de démonstration créés (mots de passe BCrypt)", comptes.size());
    }

    private Utilisateur creerCompte(String email, String nom, String prenom, Role role) {
        return new Utilisateur(email, passwordEncoder.encode(motDePasseDemo), nom, prenom, role, true);
    }
}
