package com.gestionscolaire.service;

import com.gestionscolaire.dto.InscriptionsPageDto;
import com.gestionscolaire.dto.ResultatInscriptionDto;
import com.gestionscolaire.entity.AnneeScolaire;
import com.gestionscolaire.entity.Classe;
import com.gestionscolaire.entity.Eleve;
import com.gestionscolaire.entity.Inscription;
import com.gestionscolaire.entity.Parent;
import com.gestionscolaire.entity.Role;
import com.gestionscolaire.entity.StatutInscription;
import com.gestionscolaire.entity.Utilisateur;
import com.gestionscolaire.exception.RegleMetierException;
import com.gestionscolaire.repository.AnneeScolaireRepository;
import com.gestionscolaire.repository.ClasseRepository;
import com.gestionscolaire.repository.EleveRepository;
import com.gestionscolaire.repository.InscriptionRepository;
import com.gestionscolaire.repository.NoteRepository;
import com.gestionscolaire.repository.ParentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static com.gestionscolaire.support.TestFixtures.annee;
import static com.gestionscolaire.support.TestFixtures.classe;
import static com.gestionscolaire.support.TestFixtures.eleve;
import static com.gestionscolaire.support.TestFixtures.inscription;
import static com.gestionscolaire.support.TestFixtures.parent;
import static com.gestionscolaire.support.TestFixtures.utilisateur;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InscriptionServiceTest {

    @Mock
    private InscriptionRepository inscriptionRepository;
    @Mock
    private EleveRepository eleveRepository;
    @Mock
    private ClasseRepository classeRepository;
    @Mock
    private AnneeScolaireRepository anneeScolaireRepository;
    @Mock
    private ParentRepository parentRepository;
    @Mock
    private NoteRepository noteRepository;

    private InscriptionService service;
    private AnneeScolaire annee;
    private Classe classe;
    private Classe ancienneClasse;
    private Eleve eleve;

    @BeforeEach
    void initialiser() {
        annee = annee(1L);
        classe = classe(15L, "3AC-2", "3AC", annee);
        ancienneClasse = classe(7L, "2AC-1", "2AC", annee);
        eleve = eleve(1L, "Benali", "Lina", "R132056718", utilisateur(3L, Role.ELEVE));
        service = new InscriptionService(inscriptionRepository, eleveRepository, classeRepository,
                anneeScolaireRepository, parentRepository, noteRepository, "2026-12-14");

        lenient().when(anneeScolaireRepository.findById(1L)).thenReturn(Optional.of(annee));
        lenient().when(classeRepository.findById(15L)).thenReturn(Optional.of(classe));
        lenient().when(eleveRepository.verrouillerParId(1L)).thenReturn(Optional.of(eleve));
        lenient().when(inscriptionRepository.findByEleveIdAndAnneeScolaireId(1L, 1L))
                .thenReturn(Optional.empty());
    }

    @Test
    void cree_une_inscription_validee_si_l_eleve_n_a_aucune_inscription() {
        ResultatInscriptionDto resultat = service.inscrire(1L, 15L, 1L);

        assertThat(resultat.creation()).isTrue();
        assertThat(resultat.eleveNomComplet()).isEqualTo("Lina Benali");
        assertThat(resultat.classeNom()).isEqualTo("3AC-2");
        assertThat(resultat.anneeLibelle()).isEqualTo("2026-2027");
        ArgumentCaptor<Inscription> capteur = ArgumentCaptor.forClass(Inscription.class);
        verify(inscriptionRepository).saveAndFlush(capteur.capture());
        Inscription creee = capteur.getValue();
        assertThat(creee.getStatut()).isEqualTo(StatutInscription.VALIDEE);
        assertThat(creee.getClasse()).isSameAs(classe);
        assertThat(creee.getEleve()).isSameAs(eleve);
        assertThat(creee.getAnneeScolaire()).isSameAs(annee);
        assertThat(creee.getDateInscription()).isEqualTo(LocalDate.of(2026, 12, 14));
    }

    @Test
    void valide_une_inscription_en_attente_en_changeant_classe_et_date() {
        Inscription existante = inscription(50L, eleve, ancienneClasse, annee, StatutInscription.EN_ATTENTE);
        when(inscriptionRepository.findByEleveIdAndAnneeScolaireId(1L, 1L)).thenReturn(Optional.of(existante));

        ResultatInscriptionDto resultat = service.inscrire(1L, 15L, 1L);

        assertThat(resultat.creation()).isFalse();
        assertThat(existante.getStatut()).isEqualTo(StatutInscription.VALIDEE);
        assertThat(existante.getClasse()).isSameAs(classe);
        assertThat(existante.getDateInscription()).isEqualTo(LocalDate.of(2026, 12, 14));
        verify(inscriptionRepository).saveAndFlush(existante);
    }

    @Test
    void refuse_une_inscription_deja_validee() {
        Inscription existante = inscription(50L, eleve, classe, annee, StatutInscription.VALIDEE);
        when(inscriptionRepository.findByEleveIdAndAnneeScolaireId(1L, 1L)).thenReturn(Optional.of(existante));

        assertThatThrownBy(() -> service.inscrire(1L, 15L, 1L))
                .isInstanceOf(RegleMetierException.class)
                .hasMessageContaining("déjà inscrit et validé");
        verify(inscriptionRepository, never()).saveAndFlush(any());
    }

    @Test
    void refuse_une_inscription_transferee() {
        Inscription existante = inscription(50L, eleve, classe, annee, StatutInscription.TRANSFERE);
        when(inscriptionRepository.findByEleveIdAndAnneeScolaireId(1L, 1L)).thenReturn(Optional.of(existante));

        assertThatThrownBy(() -> service.inscrire(1L, 15L, 1L))
                .isInstanceOf(RegleMetierException.class)
                .hasMessageContaining("transféré");
        verify(inscriptionRepository, never()).saveAndFlush(any());
    }

    @Test
    void refuse_un_dossier_incomplet_sans_parent() {
        Inscription existante = inscription(50L, eleve, ancienneClasse, annee, StatutInscription.INCOMPLET);
        when(inscriptionRepository.findByEleveIdAndAnneeScolaireId(1L, 1L)).thenReturn(Optional.of(existante));
        when(parentRepository.findByElevesId(1L)).thenReturn(List.of());

        assertThatThrownBy(() -> service.inscrire(1L, 15L, 1L))
                .isInstanceOf(RegleMetierException.class)
                .hasMessageContaining("aucun parent");
        verify(inscriptionRepository, never()).saveAndFlush(any());
    }

    @Test
    void accepte_un_dossier_incomplet_lorsqu_un_parent_est_rattache() {
        Inscription existante = inscription(50L, eleve, ancienneClasse, annee, StatutInscription.INCOMPLET);
        when(inscriptionRepository.findByEleveIdAndAnneeScolaireId(1L, 1L)).thenReturn(Optional.of(existante));
        Parent parent = parent(10L, "Khalid Benali", "k.benali@ibnkhaldoun.ma", utilisateur(8L, Role.PARENT));
        when(parentRepository.findByElevesId(1L)).thenReturn(List.of(parent));

        ResultatInscriptionDto resultat = service.inscrire(1L, 15L, 1L);

        assertThat(resultat.creation()).isFalse();
        assertThat(existante.getStatut()).isEqualTo(StatutInscription.VALIDEE);
        verify(inscriptionRepository).saveAndFlush(existante);
    }

    @Test
    void refuse_le_changement_de_classe_si_l_inscription_possede_des_notes() {
        Inscription existante = inscription(50L, eleve, ancienneClasse, annee, StatutInscription.EN_ATTENTE);
        when(inscriptionRepository.findByEleveIdAndAnneeScolaireId(1L, 1L)).thenReturn(Optional.of(existante));
        when(noteRepository.existsByInscriptionId(50L)).thenReturn(true);

        assertThatThrownBy(() -> service.inscrire(1L, 15L, 1L))
                .isInstanceOf(RegleMetierException.class)
                .hasMessageContaining("possède déjà des notes")
                .extracting(exception -> ((RegleMetierException) exception).getChamp())
                .isEqualTo("classeId");
        verify(inscriptionRepository, never()).saveAndFlush(any());
    }

    @Test
    void refuse_une_classe_d_une_autre_annee_scolaire() {
        AnneeScolaire autreAnnee = annee(2L);
        autreAnnee.setLibelle("2025-2026");
        Classe classeAutreAnnee = classe(15L, "3AC-2", "3AC", autreAnnee);
        when(classeRepository.findById(15L)).thenReturn(Optional.of(classeAutreAnnee));

        assertThatThrownBy(() -> service.inscrire(1L, 15L, 1L))
                .isInstanceOf(RegleMetierException.class)
                .hasMessageContaining("n'appartient pas à l'année scolaire choisie");
        verify(inscriptionRepository, never()).saveAndFlush(any());
    }

    @Test
    void valide_les_parametres_obligatoires_et_les_entites_introuvables() {
        assertThatThrownBy(() -> service.inscrire(1L, 15L, null))
                .isInstanceOf(RegleMetierException.class)
                .extracting(exception -> ((RegleMetierException) exception).getChamp())
                .isEqualTo("anneeId");

        when(anneeScolaireRepository.findById(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.inscrire(1L, 15L, 99L))
                .isInstanceOf(RegleMetierException.class)
                .extracting(exception -> ((RegleMetierException) exception).getChamp())
                .isEqualTo("anneeId");

        assertThatThrownBy(() -> service.inscrire(1L, null, 1L))
                .isInstanceOf(RegleMetierException.class)
                .extracting(exception -> ((RegleMetierException) exception).getChamp())
                .isEqualTo("classeId");

        when(classeRepository.findById(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.inscrire(1L, 99L, 1L))
                .isInstanceOf(RegleMetierException.class)
                .extracting(exception -> ((RegleMetierException) exception).getChamp())
                .isEqualTo("classeId");

        assertThatThrownBy(() -> service.inscrire(null, 15L, 1L))
                .isInstanceOf(RegleMetierException.class)
                .extracting(exception -> ((RegleMetierException) exception).getChamp())
                .isEqualTo("eleveId");

        when(eleveRepository.verrouillerParId(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.inscrire(99L, 15L, 1L))
                .isInstanceOf(RegleMetierException.class)
                .extracting(exception -> ((RegleMetierException) exception).getChamp())
                .isEqualTo("eleveId");
    }

    @Test
    void prepare_la_page_avec_les_options_et_les_inscriptions_recentes() {
        when(eleveRepository.trouverInscriptibles(1L,
                List.of(StatutInscription.VALIDEE, StatutInscription.TRANSFERE))).thenReturn(List.of(eleve));
        when(classeRepository.findByAnneeScolaireIdOrderByIdAsc(1L)).thenReturn(List.of(ancienneClasse, classe));
        when(anneeScolaireRepository.findAllByOrderByDateDebutDesc()).thenReturn(List.of(annee));
        Inscription recente = inscription(50L, eleve, classe, annee, StatutInscription.EN_ATTENTE);
        when(inscriptionRepository.rechercherRecentes(PageRequest.of(0, 5))).thenReturn(List.of(recente));

        InscriptionsPageDto page = service.preparerPage(1L, null, null);

        assertThat(page.getAnneeId()).isEqualTo(1L);
        assertThat(page.getEleves()).singleElement()
                .satisfies(option -> {
                    assertThat(option.getId()).isEqualTo(1L);
                    assertThat(option.getLibelle()).isEqualTo("Lina Benali — R132056718");
                });
        assertThat(page.getClasses()).extracting(option -> option.getNom())
                .containsExactly("2AC-1", "3AC-2");
        assertThat(page.getAnnees()).extracting(option -> option.getLibelle()).containsExactly("2026-2027");
        assertThat(page.getRecentes()).singleElement()
                .satisfies(recenteDto -> {
                    assertThat(recenteDto.getPrenom()).isEqualTo("Lina");
                    assertThat(recenteDto.getClasse()).isEqualTo("3AC-2");
                    assertThat(recenteDto.getStatut()).isEqualTo(StatutInscription.EN_ATTENTE);
                });
    }

    @Test
    void prepare_la_page_sans_annee_selectionnee_retourne_des_listes_vides() {
        when(anneeScolaireRepository.findAllByOrderByDateDebutDesc()).thenReturn(List.of(annee));
        when(inscriptionRepository.rechercherRecentes(PageRequest.of(0, 5))).thenReturn(List.of());

        InscriptionsPageDto page = service.preparerPage(null, null, null);

        assertThat(page.getAnneeId()).isNull();
        assertThat(page.getEleves()).isEmpty();
        assertThat(page.getClasses()).isEmpty();
        assertThat(page.getAnnees()).hasSize(1);
        assertThat(page.getRecentes()).isEmpty();
    }
}
