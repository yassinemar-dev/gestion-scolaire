package com.gestionscolaire.service;

import com.gestionscolaire.dto.ProgressionClasseDto;
import com.gestionscolaire.dto.SeanceJourDto;
import com.gestionscolaire.dto.TableauBordEnseignantDto;
import com.gestionscolaire.entity.AnneeScolaire;
import com.gestionscolaire.entity.Classe;
import com.gestionscolaire.entity.Enseignant;
import com.gestionscolaire.entity.Enseignement;
import com.gestionscolaire.entity.Evaluation;
import com.gestionscolaire.entity.JourSemaine;
import com.gestionscolaire.entity.Matiere;
import com.gestionscolaire.entity.Role;
import com.gestionscolaire.entity.Seance;
import com.gestionscolaire.entity.StatutInscription;
import com.gestionscolaire.exception.AccesRefuseException;
import com.gestionscolaire.repository.AnneeScolaireRepository;
import com.gestionscolaire.repository.EnseignantRepository;
import com.gestionscolaire.repository.EnseignementRepository;
import com.gestionscolaire.repository.EvaluationRepository;
import com.gestionscolaire.repository.InscriptionRepository;
import com.gestionscolaire.repository.NoteRepository;
import com.gestionscolaire.repository.SeanceRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static com.gestionscolaire.support.TestFixtures.annee;
import static com.gestionscolaire.support.TestFixtures.avecId;
import static com.gestionscolaire.support.TestFixtures.classe;
import static com.gestionscolaire.support.TestFixtures.compte;
import static com.gestionscolaire.support.TestFixtures.enseignement;
import static com.gestionscolaire.support.TestFixtures.enseignant;
import static com.gestionscolaire.support.TestFixtures.evaluation;
import static com.gestionscolaire.support.TestFixtures.matiere;
import static com.gestionscolaire.support.TestFixtures.utilisateur;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DashboardEnseignantServiceTest {

    private static final String ORDRE_MAQUETTE = "3AC-2,2AC-1,2AC-3,TC-3";

    @Mock
    private AnneeScolaireRepository anneeScolaireRepository;
    @Mock
    private EnseignantRepository enseignantRepository;
    @Mock
    private EnseignementRepository enseignementRepository;
    @Mock
    private EvaluationRepository evaluationRepository;
    @Mock
    private InscriptionRepository inscriptionRepository;
    @Mock
    private NoteRepository noteRepository;
    @Mock
    private SeanceRepository seanceRepository;

    private AnneeScolaire annee;
    private Enseignant enseignant;
    private ComptePrincipal compteEnseignant;
    private Classe classe2ac1;
    private Classe classe2ac3;
    private Classe classe3ac2;
    private Classe classeTc3;
    private Matiere maths;
    private Enseignement en2ac1;
    private Enseignement en2ac3;
    private Enseignement en3ac2;
    private Enseignement enTc3;
    private Evaluation d1_2ac1;
    private Evaluation d2_2ac1;
    private Evaluation d1_2ac3;
    private Evaluation d2_2ac3;
    private Evaluation d1_3ac2;
    private Evaluation d2_3ac2;
    private Evaluation d1_tc3;
    private Evaluation d2_tc3;
    private Evaluation future3ac2;
    private List<Evaluation> evaluations;
    private List<Object[]> effectifs;
    private List<Object[]> notes;
    private List<Seance> seances;

    @BeforeEach
    void initialiser() {
        annee = annee(1L);
        maths = matiere(1L, "Mathématiques", 1);
        var utilisateurProf = utilisateur(2L, Role.ENSEIGNANT);
        enseignant = enseignant(1L, utilisateurProf);
        compteEnseignant = new ComptePrincipal(utilisateurProf);

        classe2ac1 = classe(7L, "2AC-1", "2AC", annee);
        classe2ac3 = classe(9L, "2AC-3", "2AC", annee);
        classe3ac2 = classe(15L, "3AC-2", "3AC", annee);
        classeTc3 = classe(22L, "TC-3", "TC", annee);
        en2ac1 = enseignement(55L, enseignant, classe2ac1, maths, "7");
        en2ac3 = enseignement(73L, enseignant, classe2ac3, maths, "7");
        en3ac2 = enseignement(127L, enseignant, classe3ac2, maths, "7");
        enTc3 = enseignement(190L, enseignant, classeTc3, maths, "7");

        d1_2ac1 = evaluation(109L, en2ac1, "Devoir n°1", 1, LocalDate.of(2026, 11, 5), "1");
        d2_2ac1 = evaluation(110L, en2ac1, "Devoir n°2", 1, LocalDate.of(2026, 12, 10), "2");
        d1_2ac3 = evaluation(145L, en2ac3, "Devoir n°1", 1, LocalDate.of(2026, 11, 5), "1");
        d2_2ac3 = evaluation(146L, en2ac3, "Devoir n°2", 1, LocalDate.of(2026, 12, 10), "2");
        d1_3ac2 = evaluation(253L, en3ac2, "Devoir n°1", 1, LocalDate.of(2026, 11, 5), "1");
        d2_3ac2 = evaluation(254L, en3ac2, "Devoir n°2", 1, LocalDate.of(2026, 12, 10), "2");
        d1_tc3 = evaluation(379L, enTc3, "Devoir n°1", 1, LocalDate.of(2026, 11, 5), "1");
        d2_tc3 = evaluation(380L, enTc3, "Devoir n°2", 1, LocalDate.of(2026, 12, 10), "2");
        future3ac2 = evaluation(999L, en3ac2, "Devoir n°3", 1, LocalDate.of(2026, 12, 15), "2");
        evaluations = List.of(d1_2ac1, d1_2ac3, d1_3ac2, d1_tc3,
                d2_2ac1, d2_2ac3, d2_3ac2, d2_tc3, future3ac2);

        effectifs = List.of(
                new Object[]{7L, 34L},
                new Object[]{9L, 33L},
                new Object[]{15L, 32L},
                new Object[]{22L, 29L}
        );

        // Élèves notés aux deux devoirs : seuls ceux-ci comptent dans la tendance.
        // Les notes du devoir n°1 sans note au devoir n°2 (20 et une partie de
        // 2AC-3 / 3AC-2) ne doivent pas fausser la comparaison.
        notes = new ArrayList<>();
        ajouterPlage(notes, 109L, 1000L, 34, "10");
        ajouterPlage(notes, 145L, 2000L, 13, "10");
        ajouterPlage(notes, 145L, 2013L, 20, "20");
        ajouterPlage(notes, 253L, 3000L, 24, "12");
        ajouterPlage(notes, 253L, 3024L, 8, "20");
        ajouterPlage(notes, 379L, 4000L, 29, "15");
        ajouterPlage(notes, 110L, 1000L, 34, "12");
        ajouterPlage(notes, 146L, 2000L, 13, "12");
        ajouterPlage(notes, 254L, 3000L, 24, "11");

        Seance seance3ac2 = avecId(new Seance(en3ac2, JourSemaine.LUNDI,
                LocalTime.of(8, 30), LocalTime.of(9, 30), "Salle 12"), 1L);
        Seance seance2ac1 = avecId(new Seance(en2ac1, JourSemaine.LUNDI,
                LocalTime.of(10, 30), LocalTime.of(12, 30), "Salle 07"), 2L);
        Seance seanceTc3 = avecId(new Seance(enTc3, JourSemaine.LUNDI,
                LocalTime.of(14, 30), LocalTime.of(15, 30), "Salle 21"), 3L);
        seances = List.of(seance3ac2, seance2ac1, seanceTc3);

        lenient().when(anneeScolaireRepository.findByActiveTrue()).thenReturn(Optional.of(annee));
        lenient().when(enseignantRepository.findByUtilisateurId(2L)).thenReturn(Optional.of(enseignant));
        lenient().when(enseignementRepository.trouverPourSaisie(1L, 1L))
                .thenReturn(List.of(en2ac1, en2ac3, en3ac2, enTc3));
        lenient().when(inscriptionRepository.compterEffectifsParClasseEnseignant(
                1L, 1L, StatutInscription.TRANSFERE)).thenReturn(effectifs);
        lenient().when(evaluationRepository.trouverPourEnseignantEtSemestre(1L, 1L, 1))
                .thenReturn(evaluations);
        lenient().when(noteRepository.trouverNotesParEvaluationEtInscriptionEnseignant(
                1L, 1L, 1, StatutInscription.TRANSFERE)).thenReturn(notes);
        lenient().when(seanceRepository.trouverPourEnseignantEtJour(1L, 1L, JourSemaine.LUNDI))
                .thenReturn(seances);
    }

    private void ajouterPlage(List<Object[]> lignes, Long evaluationId, long premiereInscription,
                              int nombre, String valeur) {
        for (int index = 0; index < nombre; index++) {
            lignes.add(new Object[]{evaluationId, premiereInscription + index, new BigDecimal(valeur)});
        }
    }

    private DashboardEnseignantService service() {
        return service("2026-12-14", ORDRE_MAQUETTE);
    }

    private DashboardEnseignantService service(String dateDemo) {
        return service(dateDemo, ORDRE_MAQUETTE);
    }

    private DashboardEnseignantService service(String dateDemo, String ordreClasses) {
        return new DashboardEnseignantService(anneeScolaireRepository, enseignantRepository,
                enseignementRepository, evaluationRepository, inscriptionRepository,
                noteRepository, seanceRepository, dateDemo, 1, ordreClasses);
    }

    @Test
    void calcule_le_tableau_de_bord_complet_de_karim() {
        TableauBordEnseignantDto tableau = service().charger(compteEnseignant);

        assertThat(tableau.getSousTitre()).isEqualTo("Lundi 14 décembre 2026 · Mathématiques");
        assertThat(tableau.getMesClasses()).isEqualTo(4);
        assertThat(tableau.getMesClassesFormate()).isEqualTo("4");
        assertThat(tableau.getListeClasses()).isEqualTo("3AC-2, 2AC-1, 2AC-3, TC-3");
        assertThat(tableau.getElevesSuivis()).isEqualTo(128);
        assertThat(tableau.getElevesSuivisFormate()).isEqualTo("128");
        assertThat(tableau.getEvaluationsASaisir()).isEqualTo(3);
        assertThat(tableau.getEvaluationsASaisirFormate()).isEqualTo("3");
        assertThat(tableau.getSousTitreEvaluations()).isEqualTo("Devoir n°2 en cours");
        assertThat(tableau.getTypeSousTitreEvaluations()).isEqualTo("baisse");
        assertThat(tableau.getMoyenneGenerale()).isEqualTo("11,7");
        assertThat(tableau.getComparaisonMoyenne()).isEqualTo("1,0 vs devoir n°1");
        assertThat(tableau.getTendanceMoyenne()).isEqualTo("hausse");

        assertThat(tableau.getNombreSeances()).isEqualTo("3 séances");
        assertThat(tableau.getSeances()).extracting(SeanceJourDto::getHoraire)
                .containsExactly("08:30–09:30", "10:30–12:30", "14:30–15:30");
        assertThat(tableau.getSeances()).extracting(SeanceJourDto::getClasse)
                .containsExactly("3AC-2", "2AC-1", "TC-3");
        assertThat(tableau.getSeances()).extracting(SeanceJourDto::getSalle)
                .containsExactly("Salle 12", "Salle 07", "Salle 21");

        assertThat(tableau.getTitreProgression()).isEqualTo("Saisie des notes – Devoir n°2");
        assertThat(tableau.getUrlSaisir()).isEqualTo("/enseignant/notes?classe=15&matiere=1&evaluation=254");
        assertThat(tableau.getProgressions()).extracting(ProgressionClasseDto::getClasseNom)
                .containsExactly("3AC-2", "2AC-1", "2AC-3", "TC-3");
        assertThat(tableau.getProgressions()).extracting(ProgressionClasseDto::getProgressionTexte)
                .containsExactly("24/32", "34/34", "13/33", "0/29");
        assertThat(tableau.getProgressions()).extracting(ProgressionClasseDto::getPourcentage)
                .containsExactly(75, 100, 39, 0);
        assertThat(tableau.getProgressions()).extracting(ProgressionClasseDto::getStyleBarre)
                .containsExactly("encours", "termine", "faible", "vide");

        verify(enseignementRepository, times(1)).trouverPourSaisie(1L, 1L);
        verify(inscriptionRepository, times(1)).compterEffectifsParClasseEnseignant(
                1L, 1L, StatutInscription.TRANSFERE);
        verify(evaluationRepository, times(1)).trouverPourEnseignantEtSemestre(1L, 1L, 1);
        verify(noteRepository, times(1)).trouverNotesParEvaluationEtInscriptionEnseignant(
                1L, 1L, 1, StatutInscription.TRANSFERE);
        verify(seanceRepository, times(1)).trouverPourEnseignantEtJour(1L, 1L, JourSemaine.LUNDI);
    }

    @Test
    void tendance_compare_uniquement_les_eleves_notes_aux_deux_devoirs() {
        // Sans appariement, la moyenne du devoir n°1 (128 notes, dont 28 à 20)
        // serait 15,26 et la tendance afficherait une baisse de 3,6.
        // Sur les 71 élèves notés aux deux devoirs : 758 / 71 = 10,68,
        // soit +1,0 par rapport au devoir n°2 (828 / 71 = 11,66).
        TableauBordEnseignantDto tableau = service().charger(compteEnseignant);

        assertThat(tableau.getMoyenneGenerale()).isEqualTo("11,7");
        assertThat(tableau.getComparaisonMoyenne()).isEqualTo("1,0 vs devoir n°1");
        assertThat(tableau.getTendanceMoyenne()).isEqualTo("hausse");
    }

    @Test
    void sans_ordre_configure_les_classes_sont_triees_par_nom() {
        TableauBordEnseignantDto tableau = service("2026-12-14", "").charger(compteEnseignant);

        assertThat(tableau.getListeClasses()).isEqualTo("2AC-1, 2AC-3, 3AC-2, TC-3");
        assertThat(tableau.getProgressions()).extracting(ProgressionClasseDto::getClasseNom)
                .containsExactly("2AC-1", "2AC-3", "3AC-2", "TC-3");
    }

    @Test
    void refuse_les_autres_roles_et_un_profil_enseignant_absent() {
        assertThatThrownBy(() -> service().charger(compte(10L, Role.ADMIN)))
                .isInstanceOf(AccesRefuseException.class);
        assertThatThrownBy(() -> service().charger(compte(3L, Role.ELEVE)))
                .isInstanceOf(AccesRefuseException.class);
        assertThatThrownBy(() -> service().charger(compte(4L, Role.PARENT)))
                .isInstanceOf(AccesRefuseException.class);
        assertThatThrownBy(() -> service().charger(null))
                .isInstanceOf(AccesRefuseException.class);
        verifyNoInteractions(enseignementRepository);

        when(enseignantRepository.findByUtilisateurId(2L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service().charger(compteEnseignant))
                .isInstanceOf(AccesRefuseException.class);
    }

    @Test
    void enseignant_sans_classe_retourne_des_indicateurs_vides_sans_erreur() {
        when(enseignementRepository.trouverPourSaisie(1L, 1L)).thenReturn(List.of());
        when(inscriptionRepository.compterEffectifsParClasseEnseignant(
                1L, 1L, StatutInscription.TRANSFERE)).thenReturn(List.of());
        when(evaluationRepository.trouverPourEnseignantEtSemestre(1L, 1L, 1)).thenReturn(List.of());
        when(noteRepository.trouverNotesParEvaluationEtInscriptionEnseignant(
                1L, 1L, 1, StatutInscription.TRANSFERE)).thenReturn(List.of());
        when(seanceRepository.trouverPourEnseignantEtJour(1L, 1L, JourSemaine.LUNDI)).thenReturn(List.of());

        TableauBordEnseignantDto tableau = service().charger(compteEnseignant);

        assertThat(tableau.getSousTitre()).isEqualTo("Lundi 14 décembre 2026");
        assertThat(tableau.getMesClasses()).isZero();
        assertThat(tableau.getListeClasses()).isEmpty();
        assertThat(tableau.getElevesSuivis()).isZero();
        assertThat(tableau.getEvaluationsASaisir()).isZero();
        assertThat(tableau.getSousTitreEvaluations()).isEqualTo("Toutes les notes sont saisies");
        assertThat(tableau.getTypeSousTitreEvaluations()).isEqualTo("stable");
        assertThat(tableau.getMoyenneGenerale()).isEqualTo("–");
        assertThat(tableau.getComparaisonMoyenne()).isNull();
        assertThat(tableau.getSeances()).isEmpty();
        assertThat(tableau.getNombreSeances()).isEqualTo("0 séance");
        assertThat(tableau.getTitreProgression()).isEqualTo("Saisie des notes");
        assertThat(tableau.getUrlSaisir()).isNull();
        assertThat(tableau.getProgressions()).isEmpty();
    }

    @Test
    void toutes_les_notes_saisies_bascule_en_etat_stable_et_lien_premiere_classe() {
        List<Object[]> toutSaisi = new ArrayList<>();
        ajouterPlage(toutSaisi, 109L, 1000L, 34, "12");
        ajouterPlage(toutSaisi, 145L, 2000L, 33, "12");
        ajouterPlage(toutSaisi, 253L, 3000L, 32, "12");
        ajouterPlage(toutSaisi, 379L, 4000L, 29, "12");
        ajouterPlage(toutSaisi, 110L, 1000L, 34, "12");
        ajouterPlage(toutSaisi, 146L, 2000L, 33, "12");
        ajouterPlage(toutSaisi, 254L, 3000L, 32, "12");
        ajouterPlage(toutSaisi, 380L, 4000L, 29, "12");
        when(noteRepository.trouverNotesParEvaluationEtInscriptionEnseignant(
                1L, 1L, 1, StatutInscription.TRANSFERE)).thenReturn(toutSaisi);

        TableauBordEnseignantDto tableau = service().charger(compteEnseignant);

        assertThat(tableau.getEvaluationsASaisir()).isZero();
        assertThat(tableau.getSousTitreEvaluations()).isEqualTo("Toutes les notes sont saisies");
        assertThat(tableau.getProgressions()).extracting(ProgressionClasseDto::getPourcentage)
                .containsOnly(100);
        assertThat(tableau.getProgressions()).extracting(ProgressionClasseDto::getStyleBarre)
                .containsOnly("termine");
        assertThat(tableau.getMoyenneGenerale()).isEqualTo("12,0");
        assertThat(tableau.getComparaisonMoyenne()).isEqualTo("Stable vs devoir n°1");
        assertThat(tableau.getTendanceMoyenne()).isEqualTo("stable");
        assertThat(tableau.getUrlSaisir()).isEqualTo("/enseignant/notes?classe=15&matiere=1&evaluation=254");
    }

    @Test
    void plusieurs_libelles_incomplets_affichent_evaluations_en_cours() {
        d2_2ac3.setLibelle("Contrôle");

        TableauBordEnseignantDto tableau = service().charger(compteEnseignant);

        assertThat(tableau.getEvaluationsASaisir()).isEqualTo(3);
        assertThat(tableau.getSousTitreEvaluations()).isEqualTo("Évaluations en cours");
        assertThat(tableau.getTitreProgression()).isEqualTo("Saisie des notes");
    }

    @Test
    void moyenne_en_baisse_par_rapport_au_devoir_precedent() {
        List<Object[]> notesBaisse = new ArrayList<>();
        ajouterPlage(notesBaisse, 109L, 1000L, 34, "12");
        ajouterPlage(notesBaisse, 145L, 2000L, 13, "12");
        ajouterPlage(notesBaisse, 253L, 3000L, 24, "12");
        ajouterPlage(notesBaisse, 110L, 1000L, 34, "10");
        ajouterPlage(notesBaisse, 146L, 2000L, 13, "10");
        ajouterPlage(notesBaisse, 254L, 3000L, 24, "10");
        when(noteRepository.trouverNotesParEvaluationEtInscriptionEnseignant(
                1L, 1L, 1, StatutInscription.TRANSFERE)).thenReturn(notesBaisse);

        TableauBordEnseignantDto tableau = service().charger(compteEnseignant);

        assertThat(tableau.getMoyenneGenerale()).isEqualTo("10,0");
        assertThat(tableau.getComparaisonMoyenne()).isEqualTo("2,0 vs devoir n°1");
        assertThat(tableau.getTendanceMoyenne()).isEqualTo("baisse");
    }

    @Test
    void aucune_note_donne_une_moyenne_vide_et_des_progressions_a_zero() {
        when(noteRepository.trouverNotesParEvaluationEtInscriptionEnseignant(
                1L, 1L, 1, StatutInscription.TRANSFERE)).thenReturn(List.of());

        TableauBordEnseignantDto tableau = service().charger(compteEnseignant);

        assertThat(tableau.getMoyenneGenerale()).isEqualTo("–");
        assertThat(tableau.getComparaisonMoyenne()).isNull();
        assertThat(tableau.getTendanceMoyenne()).isNull();
        assertThat(tableau.getProgressions()).extracting(ProgressionClasseDto::getPourcentage)
                .containsOnly(0);
        assertThat(tableau.getProgressions()).extracting(ProgressionClasseDto::getStyleBarre)
                .containsOnly("vide");
        assertThat(tableau.getEvaluationsASaisir()).isEqualTo(8);
        assertThat(tableau.getUrlSaisir()).isEqualTo("/enseignant/notes?classe=15&matiere=1&evaluation=254");
    }

    @Test
    void le_dimanche_il_n_y_a_pas_de_seance_et_aucune_requete_de_seance() {
        TableauBordEnseignantDto tableau = service("2026-12-20").charger(compteEnseignant);

        assertThat(tableau.getSousTitre()).startsWith("Dimanche 20 décembre 2026");
        assertThat(tableau.getSeances()).isEmpty();
        assertThat(tableau.getNombreSeances()).isEqualTo("0 séance");
        verify(seanceRepository, never()).trouverPourEnseignantEtJour(any(), any(), any());
    }
}
