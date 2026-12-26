package com.gestionscolaire.service;

import com.gestionscolaire.dto.UtilisateurConnecteDto;
import com.gestionscolaire.entity.AnneeScolaire;
import com.gestionscolaire.entity.Classe;
import com.gestionscolaire.entity.Eleve;
import com.gestionscolaire.entity.Enseignant;
import com.gestionscolaire.entity.Inscription;
import com.gestionscolaire.entity.Matiere;
import com.gestionscolaire.entity.Role;
import com.gestionscolaire.entity.StatutInscription;
import com.gestionscolaire.repository.EnseignantRepository;
import com.gestionscolaire.repository.EnseignementRepository;
import com.gestionscolaire.repository.InscriptionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static com.gestionscolaire.support.TestFixtures.annee;
import static com.gestionscolaire.support.TestFixtures.classe;
import static com.gestionscolaire.support.TestFixtures.compte;
import static com.gestionscolaire.support.TestFixtures.eleve;
import static com.gestionscolaire.support.TestFixtures.enseignement;
import static com.gestionscolaire.support.TestFixtures.enseignant;
import static com.gestionscolaire.support.TestFixtures.inscription;
import static com.gestionscolaire.support.TestFixtures.matiere;
import static com.gestionscolaire.support.TestFixtures.utilisateur;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProfilConnecteServiceTest {

    @Mock
    private EnseignantRepository enseignantRepository;
    @Mock
    private EnseignementRepository enseignementRepository;
    @Mock
    private InscriptionRepository inscriptionRepository;

    private ProfilConnecteService service;

    @BeforeEach
    void initialiser() {
        service = new ProfilConnecteService(enseignantRepository, enseignementRepository, inscriptionRepository);
    }

    @Test
    void eleve_affiche_sa_classe_active_dans_la_topbar() {
        AnneeScolaire annee = annee(1L);
        Classe classe = classe(15L, "3AC-2", "3AC", annee);
        Eleve lina = eleve(1L, "Benali", "Lina", "R132056718", utilisateur(3L, Role.ELEVE));
        Inscription inscription = inscription(1L, lina, classe, annee, StatutInscription.VALIDEE);
        when(inscriptionRepository.trouverActiveParUtilisateurId(3L)).thenReturn(Optional.of(inscription));

        UtilisateurConnecteDto profil = service.pour(compte(3L, Role.ELEVE));

        assertThat(profil.getInitiales()).isEqualTo("PN");
        assertThat(profil.getNomComplet()).isEqualTo("Prenom3 Nom3");
        assertThat(profil.getLibelleRole()).isEqualTo("Élève · 3AC-2");
        assertThat(profil.getCouleurAvatar()).isEqualTo("orange");
    }

    @Test
    void eleve_sans_inscription_active_reste_affiche_eleve() {
        when(inscriptionRepository.trouverActiveParUtilisateurId(3L)).thenReturn(Optional.empty());

        UtilisateurConnecteDto profil = service.pour(compte(3L, Role.ELEVE));

        assertThat(profil.getLibelleRole()).isEqualTo("Élève");
        assertThat(profil.getCouleurAvatar()).isEqualTo("orange");
    }

    @Test
    void parent_et_admin_ont_leur_libelle_et_leur_couleur() {
        UtilisateurConnecteDto parent = service.pour(compte(4L, Role.PARENT));
        assertThat(parent.getLibelleRole()).isEqualTo("Parent");
        assertThat(parent.getCouleurAvatar()).isEqualTo("bleu");

        UtilisateurConnecteDto admin = service.pour(compte(10L, Role.ADMIN));
        assertThat(admin.getLibelleRole()).isEqualTo("Administratrice");
        assertThat(admin.getCouleurAvatar()).isEqualTo("sarcelle");
    }

    @Test
    void enseignant_abrege_la_matiere_mathématiques() {
        Enseignant karim = enseignant(1L, utilisateur(2L, Role.ENSEIGNANT));
        Matiere maths = matiere(1L, "Mathématiques", 1);
        Matiere physique = matiere(2L, "Physique-Chimie", 2);
        lenient().when(enseignantRepository.findByUtilisateurId(2L)).thenReturn(Optional.of(karim));

        when(enseignementRepository.trouverMatieresParEnseignantId(1L)).thenReturn(List.of(maths));
        UtilisateurConnecteDto profil = service.pour(compte(2L, Role.ENSEIGNANT));
        assertThat(profil.getLibelleRole()).isEqualTo("Enseignant · Maths");
        assertThat(profil.getCouleurAvatar()).isEqualTo("violet");

        when(enseignementRepository.trouverMatieresParEnseignantId(1L)).thenReturn(List.of(physique));
        assertThat(service.pour(compte(2L, Role.ENSEIGNANT)).getLibelleRole())
                .isEqualTo("Enseignant · Physique-Chimie");

        when(enseignementRepository.trouverMatieresParEnseignantId(1L)).thenReturn(List.of());
        assertThat(service.pour(compte(2L, Role.ENSEIGNANT)).getLibelleRole()).isEqualTo("Enseignant");
    }
}
