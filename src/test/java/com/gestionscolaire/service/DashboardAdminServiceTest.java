package com.gestionscolaire.service;

import com.gestionscolaire.dto.AlerteDashboardDto;
import com.gestionscolaire.dto.EffectifNiveauDto;
import com.gestionscolaire.dto.InscriptionRecenteDto;
import com.gestionscolaire.dto.TableauBordAdminDto;
import com.gestionscolaire.entity.AnneeScolaire;
import com.gestionscolaire.entity.Classe;
import com.gestionscolaire.entity.Eleve;
import com.gestionscolaire.entity.Inscription;
import com.gestionscolaire.entity.Role;
import com.gestionscolaire.entity.StatutInscription;
import com.gestionscolaire.repository.AbsenceRepository;
import com.gestionscolaire.repository.AnneeScolaireRepository;
import com.gestionscolaire.repository.ClasseRepository;
import com.gestionscolaire.repository.EnseignantRepository;
import com.gestionscolaire.repository.EvaluationRepository;
import com.gestionscolaire.repository.InscriptionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static com.gestionscolaire.support.TestFixtures.annee;
import static com.gestionscolaire.support.TestFixtures.avecId;
import static com.gestionscolaire.support.TestFixtures.classe;
import static com.gestionscolaire.support.TestFixtures.eleve;
import static com.gestionscolaire.support.TestFixtures.utilisateur;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DashboardAdminServiceTest {

    @Mock
    private AnneeScolaireRepository anneeScolaireRepository;
    @Mock
    private InscriptionRepository inscriptionRepository;
    @Mock
    private EnseignantRepository enseignantRepository;
    @Mock
    private ClasseRepository classeRepository;
    @Mock
    private AbsenceRepository absenceRepository;
    @Mock
    private EvaluationRepository evaluationRepository;

    private AnneeScolaire annee;
    private Classe classe3ac2;

    @BeforeEach
    void initialiser() {
        annee = annee(1L);
        classe3ac2 = classe(15L, "3AC-2", "3AC", annee);

        lenient().when(anneeScolaireRepository.findByActiveTrue()).thenReturn(Optional.of(annee));
        lenient().when(enseignantRepository.count()).thenReturn(74L);
        lenient().when(classeRepository.compterClassesEtEffectifsParNiveau(1L)).thenReturn(List.of(
                new Object[]{"3AC", 6L, 198L},
                new Object[]{"1AC", 6L, 210L},
                new Object[]{"2AC", 7L, 225L},
                new Object[]{"TC", 6L, 205L},
                new Object[]{"1BAC", 7L, 214L},
                new Object[]{"2BAC", 6L, 196L}
        ));
        lenient().when(absenceRepository.countByDateAbsence(LocalDate.of(2026, 12, 14))).thenReturn(41L);
        lenient().when(evaluationRepository.trouverEvaluationsAvecNotesManquantes(
                1L, 1, LocalDate.of(2026, 12, 14), StatutInscription.TRANSFERE))
                .thenReturn(List.<Object[]>of(new Object[]{
                        112L, "Devoir n°2", LocalDate.of(2026, 12, 11),
                        "2AC-1", "Physique-Chimie", 12L
                }));
        lenient().when(inscriptionRepository.compterInscriptionsSansParent(1L)).thenReturn(3L);
        lenient().when(inscriptionRepository.rechercherRecentes(PageRequest.of(0, 4)))
                .thenReturn(List.of(
                        inscriptionRecente(5L, "El Amrani", "Salma", "R138204419",
                                classe(7L, "2AC-1", "2AC", annee), LocalDate.of(2026, 12, 14),
                                StatutInscription.VALIDEE),
                        inscriptionRecente(6L, "Bennani", "Mehdi", "R135571208",
                                classe(20L, "1BAC-1", "1BAC", annee), LocalDate.of(2026, 12, 14),
                                StatutInscription.EN_ATTENTE),
                        inscriptionRecente(7L, "Chraibi", "Hajar", "R139027764",
                                classe(3L, "2AC-1", "2AC", annee), LocalDate.of(2026, 12, 12),
                                StatutInscription.VALIDEE),
                        inscriptionRecente(8L, "Lahlou", "Anas", "R131448902",
                                classe(22L, "TC-3", "TC", annee), LocalDate.of(2026, 12, 11),
                                StatutInscription.INCOMPLET)
                ));
    }

    private Inscription inscriptionRecente(Long id, String nom, String prenom, String code,
                                           Classe classe, LocalDate date, StatutInscription statut) {
        Eleve eleve = eleve(id, nom, prenom, code, utilisateur(100L + id, Role.ELEVE));
        return avecId(new Inscription(eleve, classe, annee, date, statut), id);
    }

    private DashboardAdminService service(String effectifPrecedent, String dateCloture) {
        return new DashboardAdminService(anneeScolaireRepository, inscriptionRepository,
                enseignantRepository, classeRepository, absenceRepository, evaluationRepository,
                "2026-12-14", 1, effectifPrecedent, dateCloture);
    }

    @Test
    void calcule_le_tableau_de_bord_complet_avec_la_configuration_de_demo() {
        TableauBordAdminDto tableau = service("1212", "2027-01-23").charger();

        assertThat(tableau.getSousTitre())
                .isEqualTo("Vue d'ensemble de l'établissement · Semestre 1 2026-2027");
        assertThat(tableau.getAnneeLibelle()).isEqualTo("2026-2027");
        assertThat(tableau.getElevesInscrits()).isEqualTo(1248);
        assertThat(tableau.getElevesInscritsFormate()).isEqualTo("1 248");
        assertThat(tableau.getComparaisonEleves()).isEqualTo("+36 par rapport à 2025-2026");
        assertThat(tableau.getTendanceEleves()).isEqualTo("hausse");
        assertThat(tableau.getEnseignants()).isEqualTo(74);
        assertThat(tableau.getEnseignantsFormate()).isEqualTo("74");
        assertThat(tableau.getSousTitreEnseignants()).isEqualTo("Stable");
        assertThat(tableau.getClasses()).isEqualTo(38);
        assertThat(tableau.getClassesFormate()).isEqualTo("38");
        assertThat(tableau.getSousTitreClasses()).isEqualTo("6 niveaux");
        assertThat(tableau.getAbsencesAujourdhui()).isEqualTo(41);
        assertThat(tableau.getAbsencesFormate()).isEqualTo("41");
        assertThat(tableau.getPourcentageAbsences()).isEqualTo("3,3 % des élèves");

        assertThat(tableau.getEffectifsNiveaux()).extracting(EffectifNiveauDto::getNiveau)
                .containsExactly("1AC", "2AC", "3AC", "TC", "1BAC", "2BAC");
        assertThat(tableau.getEffectifsNiveaux()).extracting(EffectifNiveauDto::getEffectif)
                .containsExactly(210L, 225L, 198L, 205L, 214L, 196L);
        assertThat(tableau.getEffectifsNiveaux()).extracting(EffectifNiveauDto::getHauteurPourcent)
                .containsExactly(93, 100, 88, 91, 95, 87);
        assertThat(tableau.getEffectifsNiveaux()).extracting(EffectifNiveauDto::isAccentue)
                .containsExactly(false, false, true, false, false, false);

        assertThat(tableau.getAlertes()).hasSize(3);
        assertThat(tableau.getAlertes()).extracting(AlerteDashboardDto::getType)
                .containsExactly("attention", "danger", "neutre");
        assertThat(tableau.getAlertes()).extracting(AlerteDashboardDto::getLibelle)
                .containsExactly("À traiter", "Urgent", "Info");
        assertThat(tableau.getAlertes()).extracting(AlerteDashboardDto::getTexte)
                .containsExactly(
                        "12 notes manquantes en Physique-Chimie, 2AC-1",
                        "3 dossiers sans parent associé",
                        "Clôture de la saisie des notes le 23 janvier");

        assertThat(tableau.getDernieresInscriptions()).hasSize(4);
        assertThat(tableau.getDernieresInscriptions()).extracting(InscriptionRecenteDto::getPrenom)
                .containsExactly("Salma", "Mehdi", "Hajar", "Anas");
        assertThat(tableau.getDernieresInscriptions()).extracting(InscriptionRecenteDto::getDateFormatee)
                .containsExactly("14 déc. 2026", "14 déc. 2026", "12 déc. 2026", "11 déc. 2026");
        assertThat(tableau.getDernieresInscriptions()).extracting(InscriptionRecenteDto::getLibelleStatutDashboard)
                .containsExactly("Validée", "En attente", "Validée", "Dossier incomplet");
        assertThat(tableau.getDernieresInscriptions()).extracting(InscriptionRecenteDto::getLibelleStatut)
                .containsExactly("Validée", "En attente", "Validée", "Incomplet");

        verify(anneeScolaireRepository, times(1)).findByActiveTrue();
        verify(enseignantRepository, times(1)).count();
        verify(classeRepository, times(1)).compterClassesEtEffectifsParNiveau(1L);
        verify(absenceRepository, times(1)).countByDateAbsence(LocalDate.of(2026, 12, 14));
        verify(inscriptionRepository, times(1)).rechercherRecentes(PageRequest.of(0, 4));
        verify(evaluationRepository, times(1)).trouverEvaluationsAvecNotesManquantes(
                1L, 1, LocalDate.of(2026, 12, 14), StatutInscription.TRANSFERE);
        verify(inscriptionRepository, times(1)).compterInscriptionsSansParent(1L);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "abc", "-5"})
    void masque_la_comparaison_sans_effectif_precedent_valide(String valeur) {
        TableauBordAdminDto tableau = service(valeur, "2027-01-23").charger();

        assertThat(tableau.getComparaisonEleves()).isNull();
        assertThat(tableau.getTendanceEleves()).isNull();
        assertThat(tableau.getElevesInscrits()).isEqualTo(1248);
    }

    @Test
    void masque_la_comparaison_si_le_texte_est_null() {
        TableauBordAdminDto tableau = service(null, null).charger();

        assertThat(tableau.getComparaisonEleves()).isNull();
        assertThat(tableau.getTendanceEleves()).isNull();
    }

    @ParameterizedTest
    @CsvSource({
            "1300,-52 par rapport à 2025-2026,baisse",
            "1248,Stable par rapport à 2025-2026,stable",
            "1000,+248 par rapport à 2025-2026,hausse"
    })
    void calcule_la_tendance_et_le_libelle_de_comparaison(String precedent, String texteAttendu,
                                                           String tendanceAttendue) {
        TableauBordAdminDto tableau = service(precedent, "2027-01-23").charger();

        assertThat(tableau.getComparaisonEleves()).isEqualTo(texteAttendu);
        assertThat(tableau.getTendanceEleves()).isEqualTo(tendanceAttendue);
    }

    @Test
    void utilise_un_libelle_generique_si_l_annee_n_a_pas_le_format_attendu() {
        AnneeScolaire anneeTest = avecId(new AnneeScolaire("Année test", LocalDate.of(2026, 9, 1),
                LocalDate.of(2027, 6, 30), true), 1L);
        when(anneeScolaireRepository.findByActiveTrue()).thenReturn(Optional.of(anneeTest));

        TableauBordAdminDto tableau = service("1000", null).charger();

        assertThat(tableau.getComparaisonEleves()).isEqualTo("+248 par rapport à l'année précédente");
    }

    @Test
    void alerte_au_singulier_et_cloture_le_jour_de_reference() {
        when(evaluationRepository.trouverEvaluationsAvecNotesManquantes(
                1L, 1, LocalDate.of(2026, 12, 14), StatutInscription.TRANSFERE))
                .thenReturn(List.<Object[]>of(new Object[]{
                        112L, "Devoir n°2", LocalDate.of(2026, 12, 11),
                        "2AC-1", "Physique-Chimie", 1L
                }));
        when(inscriptionRepository.compterInscriptionsSansParent(1L)).thenReturn(1L);

        TableauBordAdminDto tableau = service("1212", "2026-12-14").charger();

        assertThat(tableau.getAlertes()).extracting(AlerteDashboardDto::getTexte)
                .containsExactly(
                        "1 note manquante en Physique-Chimie, 2AC-1",
                        "1 dossier sans parent associé",
                        "Clôture de la saisie des notes le 14 décembre");
    }

    @Test
    void aucune_alerte_si_aucune_note_manquante_aucun_dossier_et_cloture_passee() {
        when(evaluationRepository.trouverEvaluationsAvecNotesManquantes(
                1L, 1, LocalDate.of(2026, 12, 14), StatutInscription.TRANSFERE))
                .thenReturn(List.of());
        when(inscriptionRepository.compterInscriptionsSansParent(1L)).thenReturn(0L);

        TableauBordAdminDto tableau = service("1212", "2026-12-13").charger();

        assertThat(tableau.getAlertes()).isEmpty();
    }

    @Test
    void gere_une_base_sans_aucun_effectif_sans_division_par_zero() {
        when(enseignantRepository.count()).thenReturn(0L);
        when(classeRepository.compterClassesEtEffectifsParNiveau(1L)).thenReturn(List.of());
        when(absenceRepository.countByDateAbsence(LocalDate.of(2026, 12, 14))).thenReturn(0L);
        when(evaluationRepository.trouverEvaluationsAvecNotesManquantes(
                1L, 1, LocalDate.of(2026, 12, 14), StatutInscription.TRANSFERE))
                .thenReturn(List.of());
        when(inscriptionRepository.compterInscriptionsSansParent(1L)).thenReturn(0L);
        when(inscriptionRepository.rechercherRecentes(PageRequest.of(0, 4))).thenReturn(List.of());

        TableauBordAdminDto tableau = service("0", null).charger();

        assertThat(tableau.getElevesInscrits()).isZero();
        assertThat(tableau.getElevesInscritsFormate()).isEqualTo("0");
        assertThat(tableau.getComparaisonEleves()).isEqualTo("Stable par rapport à 2025-2026");
        assertThat(tableau.getEnseignants()).isZero();
        assertThat(tableau.getSousTitreEnseignants()).isEqualTo("Aucun enseignant");
        assertThat(tableau.getClasses()).isZero();
        assertThat(tableau.getSousTitreClasses()).isEqualTo("0 niveau");
        assertThat(tableau.getAbsencesAujourdhui()).isZero();
        assertThat(tableau.getPourcentageAbsences()).isEqualTo("0,0 % des élèves");
        assertThat(tableau.getEffectifsNiveaux()).isEmpty();
        assertThat(tableau.getAlertes()).isEmpty();
        assertThat(tableau.getDernieresInscriptions()).isEmpty();
    }

    @Test
    void echoue_si_aucune_annee_scolaire_n_est_active() {
        when(anneeScolaireRepository.findByActiveTrue()).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service("1212", "2027-01-23").charger())
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Aucune année scolaire active");
    }
}
