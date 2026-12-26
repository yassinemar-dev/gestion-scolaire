package com.gestionscolaire.config;

import com.gestionscolaire.entity.Role;
import com.gestionscolaire.entity.Utilisateur;
import com.gestionscolaire.repository.UtilisateurRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ComptesDemoInitializerTest {

    @Mock
    private UtilisateurRepository utilisateurRepository;
    @Mock
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void initialiser() {
        lenient().when(passwordEncoder.encode(any())).thenAnswer(invocation -> "hache:" + invocation.getArgument(0));
    }

    @Test
    void cree_les_quatre_comptes_actifs_avec_mot_de_passe_hache() {
        when(utilisateurRepository.count()).thenReturn(0L);
        ComptesDemoInitializer initializer = new ComptesDemoInitializer(utilisateurRepository, passwordEncoder,
                "demo-secret");

        initializer.run(null);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<Utilisateur>> capteur = ArgumentCaptor.forClass(List.class);
        verify(utilisateurRepository).saveAll(capteur.capture());
        List<Utilisateur> comptes = capteur.getValue();
        assertThat(comptes).hasSize(4);
        assertThat(comptes).extracting(Utilisateur::getRole)
                .containsExactlyInAnyOrder(Role.ADMIN, Role.ENSEIGNANT, Role.ELEVE, Role.PARENT);
        assertThat(comptes).extracting(Utilisateur::getEmail).containsExactlyInAnyOrder(
                "n.chraibi@ibnkhaldoun.ma", "k.alaoui@ibnkhaldoun.ma",
                "l.benali@ibnkhaldoun.ma", "k.benali@ibnkhaldoun.ma");
        assertThat(comptes).allSatisfy(compte -> {
            assertThat(compte.isActif()).isTrue();
            assertThat(compte.getMotDePasse()).isEqualTo("hache:demo-secret");
            assertThat(compte.getMotDePasse()).isNotEqualTo("demo-secret");
        });
    }

    @Test
    void ne_recree_rien_si_des_utilisateurs_existent_deja() {
        when(utilisateurRepository.count()).thenReturn(4L);
        ComptesDemoInitializer initializer = new ComptesDemoInitializer(utilisateurRepository, passwordEncoder,
                "demo-secret");

        initializer.run(null);

        verify(utilisateurRepository, never()).saveAll(anyList());
    }

    @Test
    void refuse_un_mot_de_passe_de_demo_vide() {
        when(utilisateurRepository.count()).thenReturn(0L);
        ComptesDemoInitializer initializer = new ComptesDemoInitializer(utilisateurRepository, passwordEncoder, "  ");

        assertThatThrownBy(() -> initializer.run(null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("DEMO_PASSWORD");
        verify(utilisateurRepository, never()).saveAll(anyList());
    }
}
