package com.gestionscolaire.service;

import com.gestionscolaire.dto.BulletinDto;
import com.gestionscolaire.dto.CoursJourDto;
import com.gestionscolaire.dto.DerniereNoteDto;
import com.gestionscolaire.dto.TableauBordEleveDto;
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
import com.gestionscolaire.repository.AbsenceRepository;
import com.gestionscolaire.repository.AnneeScolaireRepository;
import com.gestionscolaire.repository.EvaluationRepository;
import com.gestionscolaire.repository.NoteRepository;
import com.gestionscolaire.repository.SeanceRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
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
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DashboardEleveServiceTest {

    @Mock
    private AnneeScolaireRepository anneeScolaireRepository;
    @Mock
    private BulletinService bulletinService;
    @Mock
    private AbsenceRepository absenceRepository;
    @Mock
    private EvaluationRepository evaluationRepository;
    @Mock
    private NoteRepository noteRepository;
    @Mock
    private SeanceRepository seanceRepository;

    private AnneeScolaire annee;
    private ComptePrincipal compteEleve;
    private BulletinDto bulletinLina;
    private Evaluation prochainDevoir;
    private List<Object[]> notes;
    private List<Seance> seances;

    @BeforeEach
    void initialiser() {
        annee = annee(1L);
        var utilisateurEleve = utilisateur(3L, Role.ELEVE);
        compteEleve = new ComptePrincipal(utilisateurEleve);
        bulletinLina = new BulletinDto(1L, "Benali", "Lina", "R132056718", "3AC-2", 32,
                "2026-2027", 1, List.of(), "14,31", "12,00", "4e / 32",
                "2 demi-journées", "Tableau d'honneur", "succes", false,
                "bulletin-3AC-2-Lina-Benali-2026-2027-S1.pdf");

        Classe classe = classe(15L, "3AC-2", "3AC", annee);
        Enseignant enseignant = enseignant(1L, utilisateur(2L, Role.ENSEIGNANT));
        Matiere physique = matiere(2L, "Physique-Chimie", 2);
        Enseignement enseignementPhysique = enseignement(60L, enseignant, classe, physique, "5");
        prochainDevoir = evaluation(685L, enseignementPhysique, "Devoir n°3", 1,
                LocalDate.of(2026, 12, 15), "2");

        notes = List.of(
                new Object[]{"Mathématiques", "Devoir n°2", LocalDate.of(2026, 12, 10), new BigDecimal("16.00")},
                new Object[]{"Physique-Chimie", "Devoir n°2", LocalDate.of(2026, 12, 9), new BigDecimal("15.00")},
                new Object[]{"Français", "Devoir n°2", LocalDate.of(2026, 12, 8), new BigDecimal("13.50")},
                new Object[]{"Histoire-Géographie", "Contrôle", LocalDate.of(2026, 12, 7), new BigDecimal("9.50")}
        );

        seances = List.of(
                seance(1L, enseignementPhysique, "Physique-Chimie", LocalTime.of(8, 30), "Salle 12"),
                seance(2L, enseignementPhysique, "Français", LocalTime.of(9, 30), "Salle 12"),
                seance(3L, enseignementPhysique, "Anglais", LocalTime.of(10, 30), "Salle 05"),
                seance(4L, enseignementPhysique, "Sciences de la vie et de la Terre", LocalTime.of(14, 30), "Labo 2")
        );

        lenient().when(anneeScolaireRepository.findByActiveTrue()).thenReturn(Optional.of(annee));
        lenient().when(bulletinService.bulletinEleveConnecte(compteEleve)).thenReturn(bulletinLina);
        lenient().when(absenceRepository.compterParEleve(
                List.of(1L), annee.getDateDebut(), annee.getDateFin()))
                .thenReturn(List.<Object[]>of(new Object[]{1L, 2L, 1L}));
        lenient().when(evaluationRepository.trouverProchainsPourEleve(
                any(), any(), anyInt(), any(), any(), any()))
                .thenReturn(List.of(prochainDevoir));
        lenient().when(noteRepository.trouverDernieresNotesEleve(
                any(), any(), anyInt(), any(), any()))
                .thenReturn(notes);
        lenient().when(seanceRepository.trouverPourEleveEtJour(
                any(), any(), any(), any()))
                .thenReturn(seances);
    }

    private Seance seance(Long id, Enseignement enseignement, String matiereNom,
                          LocalTime heureDebut, String salle) {
        Classe classe = enseignement.getClasse();
        Matiere matiere = matiere(id + 10, matiereNom, id.intValue());
        Enseignement seanceEnseignement = enseignement(id + 100, enseignement.getEnseignant(), classe,
                matiere, "1");
        return avecId(new Seance(seanceEnseignement, JourSemaine.LUNDI,
                heureDebut, heureDebut.plusHours(1), salle), id);
    }

    private DashboardEleveService service() {
        return service("2026-12-14", "6");
    }

    private DashboardEleveService service(String dateDemo, String rangPrecedent) {
        return new DashboardEleveService(anneeScolaireRepository, bulletinService, absenceRepository,
                evaluationRepository, noteRepository, seanceRepository, dateDemo, 1, rangPrecedent);
    }

    @Test
    void calcule_le_tableau_de_bord_de_lina_avec_bulletin_et_donnees_reelles() {
        TableauBordEleveDto tableau = service().charger(compteEleve);

        assertThat(tableau.getSousTitre()).isEqualTo("3AC-2 · Massar R132056718");
        assertThat(tableau.getMoyenneGenerale()).isEqualTo("14,31");
        assertThat(tableau.getSemestreLibelle()).isEqualTo("Semestre 1");
        assertThat(tableau.getRang()).isEqualTo("4e / 32");
        assertThat(tableau.getEvolutionRang()).isEqualTo("▲ 2 places");
        assertThat(tableau.getTendanceRang()).isEqualTo("hausse");
        assertThat(tableau.getAbsences()).isEqualTo("2");
        assertThat(tableau.getAbsencesDetail()).isEqualTo("demi-journées, dont 1 justifiée");
        assertThat(tableau.getProchainDevoirMatiere()).isEqualTo("Physique-Chimie");
        assertThat(tableau.getProchainDevoirDate()).isEqualTo("mardi 15 décembre");

        assertThat(tableau.getDernieresNotes()).hasSize(4);
        assertThat(tableau.getDernieresNotes()).extracting(DerniereNoteDto::getMatiere)
                .containsExactly("Mathématiques", "Physique-Chimie", "Français", "Histoire-Géographie");
        assertThat(tableau.getDernieresNotes()).extracting(DerniereNoteDto::getNote)
                .containsExactly("16", "15", "13,5", "9,5");
        assertThat(tableau.getDernieresNotes()).extracting(DerniereNoteDto::getDate)
                .containsExactly("10 déc.", "9 déc.", "8 déc.", "7 déc.");
        assertThat(tableau.getDernieresNotes()).extracting(DerniereNoteDto::getTypeBadge)
                .containsExactly("succes", "succes", "attention", "danger");

        assertThat(tableau.getCoursDuJour()).hasSize(4);
        assertThat(tableau.getCoursDuJour()).extracting(CoursJourDto::getHoraire)
                .containsExactly("08:30", "09:30", "10:30", "14:30");
        assertThat(tableau.getCoursDuJour()).extracting(CoursJourDto::getDetails)
                .containsExactly("Physique-Chimie · Salle 12", "Français · Salle 12",
                        "Anglais · Salle 05", "Sciences de la vie et de la Terre · Labo 2");

        verify(bulletinService).bulletinEleveConnecte(compteEleve);
        verify(absenceRepository).compterParEleve(List.of(1L), annee.getDateDebut(), annee.getDateFin());
        verify(evaluationRepository).trouverProchainsPourEleve(1L, 1L, 1, LocalDate.of(2026, 12, 14),
                StatutInscription.TRANSFERE, PageRequest.of(0, 1));
        verify(noteRepository).trouverDernieresNotesEleve(1L, 1L, 1,
                StatutInscription.TRANSFERE, PageRequest.of(0, 4));
        verify(seanceRepository).trouverPourEleveEtJour(1L, 1L, JourSemaine.LUNDI,
                StatutInscription.TRANSFERE);
    }

    @Test
    void masque_l_evolution_quand_le_rang_precedent_est_absent_ou_invalide() {
        for (String configuration : List.of("", "   ", "abc", "0", "-3")) {
            TableauBordEleveDto tableau = service("2026-12-14", configuration).charger(compteEleve);

            assertThat(tableau.getMoyenneGenerale()).isEqualTo("14,31");
            assertThat(tableau.getRang()).isEqualTo("4e / 32");
            assertThat(tableau.getEvolutionRang()).isNull();
            assertThat(tableau.getTendanceRang()).isNull();
        }
    }

    @Test
    void exprime_baisse_stabilite_et_progression_d_un_seul_rang() {
        assertThat(service("2026-12-14", "2").charger(compteEleve).getEvolutionRang())
                .isEqualTo("▼ 2 places");
        assertThat(service("2026-12-14", "2").charger(compteEleve).getTendanceRang())
                .isEqualTo("baisse");

        TableauBordEleveDto stable = service("2026-12-14", "4").charger(compteEleve);
        assertThat(stable.getEvolutionRang()).isEqualTo("Stable");
        assertThat(stable.getTendanceRang()).isEqualTo("stable");

        TableauBordEleveDto unePlace = service("2026-12-14", "5").charger(compteEleve);
        assertThat(unePlace.getEvolutionRang()).isEqualTo("▲ 1 place");
        assertThat(unePlace.getTendanceRang()).isEqualTo("hausse");
    }

    @Test
    void gere_une_absence_non_justifiee_et_l_absence_totale() {
        when(absenceRepository.compterParEleve(List.of(1L), annee.getDateDebut(), annee.getDateFin()))
                .thenReturn(List.<Object[]>of(new Object[]{1L, 1L, 0L}));
        TableauBordEleveDto uneAbsence = service().charger(compteEleve);
        assertThat(uneAbsence.getAbsences()).isEqualTo("1");
        assertThat(uneAbsence.getAbsencesDetail()).isEqualTo("demi-journée");

        when(absenceRepository.compterParEleve(List.of(1L), annee.getDateDebut(), annee.getDateFin()))
                .thenReturn(List.of());
        TableauBordEleveDto aucune = service().charger(compteEleve);
        assertThat(aucune.getAbsences()).isEqualTo("0");
        assertThat(aucune.getAbsencesDetail()).isEqualTo("Aucune absence");
    }

    @Test
    void affiche_les_etats_vides_sans_note_ni_devoir_ni_cours() {
        when(evaluationRepository.trouverProchainsPourEleve(
                any(), any(), anyInt(), any(), any(), any())).thenReturn(List.of());
        when(noteRepository.trouverDernieresNotesEleve(
                any(), any(), anyInt(), any(), any())).thenReturn(List.of());
        when(seanceRepository.trouverPourEleveEtJour(any(), any(), any(), any())).thenReturn(List.of());
        when(absenceRepository.compterParEleve(List.of(1L), annee.getDateDebut(), annee.getDateFin()))
                .thenReturn(List.of());

        TableauBordEleveDto tableau = service().charger(compteEleve);

        assertThat(tableau.getProchainDevoirMatiere()).isEqualTo("–");
        assertThat(tableau.getProchainDevoirDate()).isEqualTo("Aucun devoir à venir");
        assertThat(tableau.getDernieresNotes()).isEmpty();
        assertThat(tableau.getCoursDuJour()).isEmpty();
        assertThat(tableau.getAbsences()).isEqualTo("0");
        assertThat(tableau.getAbsencesDetail()).isEqualTo("Aucune absence");
        assertThat(tableau.getMoyenneGenerale()).isEqualTo("14,31");
    }

    @Test
    void le_dimanche_ne_charge_pas_les_seances() {
        TableauBordEleveDto tableau = service("2026-12-20", "6").charger(compteEleve);

        assertThat(tableau.getCoursDuJour()).isEmpty();
        verify(seanceRepository, never()).trouverPourEleveEtJour(any(), any(), any(), any());
    }

    @Test
    void refuse_les_autres_roles_avant_toute_lecture() {
        assertThatThrownBy(() -> service().charger(compte(10L, Role.ADMIN)))
                .isInstanceOf(AccesRefuseException.class);
        assertThatThrownBy(() -> service().charger(compte(2L, Role.ENSEIGNANT)))
                .isInstanceOf(AccesRefuseException.class);
        assertThatThrownBy(() -> service().charger(compte(4L, Role.PARENT)))
                .isInstanceOf(AccesRefuseException.class);
        assertThatThrownBy(() -> service().charger(null))
                .isInstanceOf(AccesRefuseException.class);
        verifyNoInteractions(anneeScolaireRepository, bulletinService, absenceRepository,
                evaluationRepository, noteRepository, seanceRepository);
    }

    @Test
    void refuse_un_profil_eleve_introuvable_ou_une_absence_d_annee_active() {
        when(bulletinService.bulletinEleveConnecte(compteEleve))
                .thenThrow(new AccesRefuseException("Profil élève introuvable."));
        assertThatThrownBy(() -> service().charger(compteEleve))
                .isInstanceOf(AccesRefuseException.class)
                .hasMessage("Profil élève introuvable.");

        when(anneeScolaireRepository.findByActiveTrue()).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service().charger(compte(3L, Role.ELEVE)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Aucune année scolaire active");
    }
}
