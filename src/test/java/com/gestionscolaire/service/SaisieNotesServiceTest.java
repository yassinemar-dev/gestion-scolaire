package com.gestionscolaire.service;

import com.gestionscolaire.dto.LigneNoteDto;
import com.gestionscolaire.dto.NotesPageDto;
import com.gestionscolaire.entity.AnneeScolaire;
import com.gestionscolaire.entity.Classe;
import com.gestionscolaire.entity.Eleve;
import com.gestionscolaire.entity.Enseignant;
import com.gestionscolaire.entity.Enseignement;
import com.gestionscolaire.entity.Evaluation;
import com.gestionscolaire.entity.Inscription;
import com.gestionscolaire.entity.Matiere;
import com.gestionscolaire.entity.Note;
import com.gestionscolaire.entity.Role;
import com.gestionscolaire.entity.StatutInscription;
import com.gestionscolaire.entity.Utilisateur;
import com.gestionscolaire.exception.AccesRefuseException;
import com.gestionscolaire.repository.AnneeScolaireRepository;
import com.gestionscolaire.repository.EnseignantRepository;
import com.gestionscolaire.repository.EnseignementRepository;
import com.gestionscolaire.repository.EvaluationRepository;
import com.gestionscolaire.repository.InscriptionRepository;
import com.gestionscolaire.repository.NoteRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static com.gestionscolaire.support.TestFixtures.annee;
import static com.gestionscolaire.support.TestFixtures.classe;
import static com.gestionscolaire.support.TestFixtures.compte;
import static com.gestionscolaire.support.TestFixtures.eleve;
import static com.gestionscolaire.support.TestFixtures.enseignement;
import static com.gestionscolaire.support.TestFixtures.enseignant;
import static com.gestionscolaire.support.TestFixtures.evaluation;
import static com.gestionscolaire.support.TestFixtures.inscription;
import static com.gestionscolaire.support.TestFixtures.matiere;
import static com.gestionscolaire.support.TestFixtures.note;
import static com.gestionscolaire.support.TestFixtures.utilisateur;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SaisieNotesServiceTest {

    @Mock
    private EnseignementRepository enseignementRepository;
    @Mock
    private EvaluationRepository evaluationRepository;
    @Mock
    private InscriptionRepository inscriptionRepository;
    @Mock
    private NoteRepository noteRepository;
    @Mock
    private EnseignantRepository enseignantRepository;
    @Mock
    private AnneeScolaireRepository anneeScolaireRepository;

    private SaisieNotesService service;
    private AnneeScolaire annee;
    private Evaluation evaluation;
    private Evaluation evaluationFuture;
    private Inscription inscriptionLina;
    private Inscription inscriptionOmar;
    private Inscription inscriptionTransferee;
    private ComptePrincipal admin;
    private ComptePrincipal enseignantCompte;

    @BeforeEach
    void initialiser() {
        annee = annee(1L);
        Classe classe = classe(15L, "3AC-2", "3AC", annee);
        Matiere matiere = matiere(1L, "Mathématiques", 1);
        Utilisateur utilisateurEnseignant = utilisateur(2L, Role.ENSEIGNANT);
        Enseignant enseignant = enseignant(1L, utilisateurEnseignant);
        Enseignement enseignement = enseignement(127L, enseignant, classe, matiere, "7");
        evaluation = evaluation(254L, enseignement, "Devoir n°2", 1, LocalDate.of(2026, 12, 10), "2");
        evaluationFuture = evaluation(255L, enseignement, "Devoir n°3", 1, LocalDate.of(2026, 12, 15), "2");

        Eleve lina = eleve(1L, "Benali", "Lina", "R132056718", utilisateur(3L, Role.ELEVE));
        Eleve omar = eleve(2L, "Idrissi", "Omar", "R134411093", utilisateur(4L, Role.ELEVE));
        Eleve transfere = eleve(3L, "Skalli", "Reda", "R133319874", utilisateur(5L, Role.ELEVE));
        inscriptionLina = inscription(101L, lina, classe, annee, StatutInscription.VALIDEE);
        inscriptionOmar = inscription(102L, omar, classe, annee, StatutInscription.VALIDEE);
        inscriptionTransferee = inscription(103L, transfere, classe, annee, StatutInscription.TRANSFERE);

        admin = compte(10L, Role.ADMIN);
        enseignantCompte = new ComptePrincipal(utilisateurEnseignant);

        service = new SaisieNotesService(enseignementRepository, evaluationRepository,
                inscriptionRepository, noteRepository, enseignantRepository, anneeScolaireRepository,
                "2026-12-14", 1);

        lenient().when(anneeScolaireRepository.findByActiveTrue()).thenReturn(Optional.of(annee));
        lenient().when(enseignementRepository.trouverPourSaisie(1L, null)).thenReturn(List.of(enseignement));
        lenient().when(enseignementRepository.trouverPourSaisie(1L, 1L)).thenReturn(List.of(enseignement));
        lenient().when(enseignantRepository.findByUtilisateurId(2L)).thenReturn(Optional.of(enseignant));
        lenient().when(evaluationRepository.findByEnseignementIdAndSemestreOrderByDateEvaluationAscIdAsc(127L, 1))
                .thenReturn(List.of(evaluation));
        lenient().when(evaluationRepository.verrouillerParId(254L)).thenReturn(Optional.of(evaluation));
        lenient().when(inscriptionRepository.trouverPourSaisieNotes(15L, 1L))
                .thenReturn(List.of(inscriptionLina, inscriptionOmar, inscriptionTransferee));
        lenient().when(noteRepository.trouverParEvaluation(254L)).thenReturn(List.of());
    }

    @Test
    void prepare_la_page_avec_evaluation_par_defaut_et_sans_transfere() {
        NotesPageDto page = service.preparerPage(null, null, null, admin);

        assertThat(page.getClasseId()).isEqualTo(15L);
        assertThat(page.getMatiereId()).isEqualTo(1L);
        assertThat(page.getEvaluationId()).isEqualTo(254L);
        assertThat(page.getCoefficient()).isEqualTo("2");
        assertThat(page.getLignes()).extracting(LigneNoteDto::getInscriptionId)
                .containsExactly(101L, 102L);
        assertThat(page.getLignes()).allMatch(ligne -> ligne.getErreur() == null);
        assertThat(page.getTexteCompteur()).isEqualTo("0 note saisie sur 2 · moyenne provisoire –");
    }

    @Test
    void choisit_la_derniere_evaluation_datee_au_plus_tard_a_la_date_de_demo() {
        when(evaluationRepository.findByEnseignementIdAndSemestreOrderByDateEvaluationAscIdAsc(127L, 1))
                .thenReturn(List.of(evaluation, evaluationFuture));

        NotesPageDto page = service.preparerPage(15L, 1L, null, admin);

        assertThat(page.getEvaluationId()).isEqualTo(254L);
    }

    @Test
    void choisit_la_derniere_evaluation_si_toutes_sont_futures() {
        when(evaluationRepository.findByEnseignementIdAndSemestreOrderByDateEvaluationAscIdAsc(127L, 1))
                .thenReturn(List.of(evaluationFuture));

        NotesPageDto page = service.preparerPage(15L, 1L, null, admin);

        assertThat(page.getEvaluationId()).isEqualTo(255L);
    }

    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
            "0;0.00;0",
            "20;20.00;20",
            "12,5;12.50;12,5",
            "12.25;12.25;12,25",
            "0,00;0.00;0",
            "20,00;20.00;20"
    })
    void enregistrer_accepte_les_notes_valides_et_les_normalise(String saisie, String valeurAttendue,
                                                                 String affichageAttendu) {
        Map<String, String> saisies = Map.of("101", saisie, "102", "");

        NotesPageDto page = service.enregistrer(15L, 1L, 254L, saisies, admin);

        assertThat(page.isContientErreurs()).isFalse();
        assertThat(page.isEnregistrementEffectue()).isTrue();
        assertThat(page.getLignes().get(0).getValeurSaisie()).isEqualTo(affichageAttendu);
        ArgumentCaptor<Note> capteur = ArgumentCaptor.forClass(Note.class);
        verify(noteRepository).save(capteur.capture());
        Note enregistree = capteur.getValue();
        assertThat(enregistree.getValeur()).isEqualByComparingTo(valeurAttendue);
        assertThat(enregistree.getEvaluation()).isSameAs(evaluation);
        assertThat(enregistree.getInscription()).isSameAs(inscriptionLina);
        verify(evaluationRepository).verrouillerParId(254L);
    }

    @Test
    void enregistrer_avec_champ_vide_supprime_la_note_existante() {
        Note existante = note(500L, evaluation, inscriptionLina, "10");
        when(noteRepository.trouverParEvaluation(254L)).thenReturn(List.of(existante));

        NotesPageDto page = service.enregistrer(15L, 1L, 254L, Map.of("101", "", "102", ""), admin);

        verify(noteRepository).delete(existante);
        verify(noteRepository, never()).save(any());
        assertThat(page.isEnregistrementEffectue()).isTrue();
        assertThat(page.getNotesSaisies()).isZero();
        assertThat(page.getMoyenneProvisoire()).isNull();
        assertThat(page.getLignes().get(0).getValeurSaisie()).isEmpty();
    }

    @Test
    void enregistrer_met_a_jour_une_note_existante_sans_la_dupliquer() {
        Note existante = note(500L, evaluation, inscriptionLina, "10");
        when(noteRepository.trouverParEvaluation(254L)).thenReturn(List.of(existante));

        NotesPageDto page = service.enregistrer(15L, 1L, 254L, Map.of("101", "15,5", "102", ""), admin);

        assertThat(page.isEnregistrementEffectue()).isTrue();
        assertThat(existante.getValeur()).isEqualByComparingTo("15.50");
        verify(noteRepository).save(existante);
        assertThat(page.getLignes().get(0).getValeurSaisie()).isEqualTo("15,5");
    }

    @ParameterizedTest
    @ValueSource(strings = {"-0,5", "20,5", "15,555", "abc", "15,", "21"})
    void une_valeur_invalide_bloque_tout_enregistrement_et_conserve_les_saisies(String saisieInvalide) {
        NotesPageDto page = service.enregistrer(15L, 1L, 254L,
                Map.of("101", saisieInvalide, "102", "14,5"), admin);

        assertThat(page.isContientErreurs()).isTrue();
        assertThat(page.isEnregistrementEffectue()).isFalse();
        assertThat(page.getLignes().get(0).getValeurSaisie()).isEqualTo(saisieInvalide);
        assertThat(page.getLignes().get(0).getErreur()).isNotBlank();
        assertThat(page.getLignes().get(1).getValeurSaisie()).isEqualTo("14,5");
        assertThat(page.getLignes().get(1).getErreur()).isNull();
        assertThat(page.getNotesSaisies()).isEqualTo(1);
        assertThat(page.getMoyenneProvisoire()).isEqualTo("14,5");
        verify(noteRepository, never()).save(any());
        verify(noteRepository, never()).delete(any());
    }

    @Test
    void une_note_superieure_a_20_a_un_message_specifique() {
        NotesPageDto page = service.enregistrer(15L, 1L, 254L,
                Map.of("101", "20,5", "102", ""), admin);

        assertThat(page.getLignes().get(0).getErreur()).isEqualTo("La note ne peut pas dépasser 20.");
        assertThat(page.getLignes().get(0).getValeurSaisie()).isEqualTo("20,5");
        verify(noteRepository, never()).save(any());
    }

    @Test
    void calcule_le_compteur_et_la_moyenne_provisoire_arrondie() {
        NotesPageDto page = service.enregistrer(15L, 1L, 254L,
                Map.of("101", "10", "102", "15"), admin);

        assertThat(page.getNotesSaisies()).isEqualTo(2);
        assertThat(page.getTotalEleves()).isEqualTo(2);
        assertThat(page.getMoyenneProvisoire()).isEqualTo("12,5");
        assertThat(page.getTexteCompteur()).isEqualTo("2 notes saisies sur 2 · moyenne provisoire 12,5");
    }

    @Test
    void refuse_une_requete_forgee_avec_une_inscription_inconnue() {
        assertThatThrownBy(() -> service.enregistrer(15L, 1L, 254L,
                Map.of("999", "12", "102", "13"), admin))
                .isInstanceOf(AccesRefuseException.class);
        verify(noteRepository, never()).save(any());
        verify(noteRepository, never()).delete(any());
    }

    @Test
    void refuse_une_requete_forgee_sans_toutes_les_inscriptions() {
        assertThatThrownBy(() -> service.enregistrer(15L, 1L, 254L, Map.of("101", "12"), admin))
                .isInstanceOf(AccesRefuseException.class);
        verify(noteRepository, never()).save(any());
        verify(noteRepository, never()).delete(any());
    }

    @Test
    void refuse_une_cle_d_inscription_non_numerique() {
        assertThatThrownBy(() -> service.enregistrer(15L, 1L, 254L,
                Map.of("101", "12", "102", "13", "abc", "14"), admin))
                .isInstanceOf(AccesRefuseException.class);
    }

    @Test
    void refuse_une_selection_incomplete() {
        assertThatThrownBy(() -> service.enregistrer(null, 1L, 254L, Map.of(), admin))
                .isInstanceOf(AccesRefuseException.class);
    }

    @Test
    void refuse_un_role_non_autorise() {
        ComptePrincipal eleve = compte(3L, Role.ELEVE);
        assertThatThrownBy(() -> service.preparerPage(15L, 1L, 254L, eleve))
                .isInstanceOf(AccesRefuseException.class);
        verifyNoInteractions(enseignementRepository);
    }

    @Test
    void enseignant_accede_a_ses_classes_et_sa_matiere() {
        NotesPageDto page = service.preparerPage(15L, 1L, 254L, enseignantCompte);

        assertThat(page.getClasseId()).isEqualTo(15L);
        assertThat(page.getMatiereId()).isEqualTo(1L);
    }

    @Test
    void enseignant_refuse_une_classe_non_affectee() {
        assertThatThrownBy(() -> service.preparerPage(99L, 1L, 254L, enseignantCompte))
                .isInstanceOf(AccesRefuseException.class);
    }

    @Test
    void enseignant_refuse_une_matiere_non_enseignee() {
        assertThatThrownBy(() -> service.preparerPage(15L, 2L, 254L, enseignantCompte))
                .isInstanceOf(AccesRefuseException.class);
    }

    @Test
    void refuse_une_evaluation_d_un_autre_enseignement() {
        assertThatThrownBy(() -> service.preparerPage(15L, 1L, 999L, admin))
                .isInstanceOf(AccesRefuseException.class);
    }

    @Test
    void enregistrer_demande_le_verrou_de_l_evaluation_avant_ecriture() {
        service.enregistrer(15L, 1L, 254L, Map.of("101", "12", "102", "13"), admin);

        verify(evaluationRepository).verrouillerParId(254L);
        ArgumentCaptor<Note> capteur = ArgumentCaptor.forClass(Note.class);
        verify(noteRepository, org.mockito.Mockito.times(2)).save(capteur.capture());
        assertThat(capteur.getAllValues()).extracting(Note::getValeur)
                .containsExactly(new BigDecimal("12.00"), new BigDecimal("13.00"));
    }
}
