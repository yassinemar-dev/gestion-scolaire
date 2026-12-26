package com.gestionscolaire.service;

import com.gestionscolaire.entity.Role;
import com.gestionscolaire.entity.Utilisateur;
import com.gestionscolaire.repository.UtilisateurRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;

import static com.gestionscolaire.support.TestFixtures.utilisateur;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UtilisateurDetailsServiceTest {

    @Mock
    private UtilisateurRepository utilisateurRepository;

    @Test
    void charge_le_compte_par_email_en_ignorant_la_casse_et_les_espaces() {
        Utilisateur compte = utilisateur(5L, Role.ADMIN);
        compte.setEmail("n.chraibi@ibnkhaldoun.ma");
        when(utilisateurRepository.findByEmailIgnoreCase("n.chraibi@ibnkhaldoun.ma"))
                .thenReturn(Optional.of(compte));
        UtilisateurDetailsService service = new UtilisateurDetailsService(utilisateurRepository);

        UserDetails details = service.loadUserByUsername("  n.chraibi@ibnkhaldoun.ma  ");

        assertThat(details).isInstanceOf(ComptePrincipal.class);
        assertThat(details.getUsername()).isEqualTo("n.chraibi@ibnkhaldoun.ma");
        assertThat(details.getAuthorities()).extracting(Object::toString).containsExactly("ROLE_ADMIN");
        assertThat(details.isEnabled()).isTrue();
    }

    @Test
    void refuse_un_compte_inconnu() {
        when(utilisateurRepository.findByEmailIgnoreCase("inconnu@example.ma")).thenReturn(Optional.empty());
        UtilisateurDetailsService service = new UtilisateurDetailsService(utilisateurRepository);

        assertThatThrownBy(() -> service.loadUserByUsername("inconnu@example.ma"))
                .isInstanceOf(UsernameNotFoundException.class);
    }
}
