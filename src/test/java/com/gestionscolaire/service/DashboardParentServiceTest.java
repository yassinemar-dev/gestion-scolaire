package com.gestionscolaire.service;

import com.gestionscolaire.dto.BulletinDto;
import com.gestionscolaire.dto.DerniereNoteDto;
import com.gestionscolaire.dto.EnfantDashboardDto;
import com.gestionscolaire.dto.SelectionBulletinDto;
import com.gestionscolaire.dto.TableauBordParentDto;
import com.gestionscolaire.entity.AnneeScolaire;
import com.gestionscolaire.entity.Role;
import com.gestionscolaire.entity.StatutInscription;
import com.gestionscolaire.exception.AccesRefuseException;
import com.gestionscolaire.repository.AbsenceRepository;
import com.gestionscolaire.repository.AnneeScolaireRepository;
import com.gestionscolaire.repository.NoteRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static com.gestionscolaire.support.TestFixtures.annee;
import static com.gestionscolaire.support.TestFixtures.compte;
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
class DashboardParentServiceTest {

    @Mock
    private AnneeScolaireRepository anneeScolaireRepository;
    @Mock
    private BulletinService bulletinService;
    @Mock
    private AbsenceRepository absenceRepository;
    @Mock
    private NoteRepository noteRepository;

    private AnneeScolaire annee;
    private ComptePrincipal compteParent;
    private SelectionBulletinDto selectionLina;
    private SelectionBulletinDto selectionAdam;
    private BulletinDto bulletinLina;
    private BulletinDto bulletinAdam;
    private List<Object[]> notesLina;

    @BeforeEach
    void initialiser() {
        annee = annee(1L);
        compteParent = compte(4L, Role.PARENT);
        selectionLina = new SelectionBulletinDto(1L, "Benali", "Lina", "R132056718", "3AC-2");
        selectionAdam = new SelectionBulletinDto(11L, "Benali", "Adam", "R722601748", "1AC-1");
        bulletinLina = new BulletinDto(1L, "Benali", "Lina", "R132056718", "3AC-2", 32,
                "2026-2027", 1, List.of(), "14,31", "12,00", "4e / 32",
                "2 demi-journées", "Tableau d'honneur", "succes", false,
                "bulletin-3AC-2-Lina-Benali-2026-2027-S1.pdf");
        bulletinAdam = new BulletinDto(11L, "Benali", "Adam", "R722601748", "1AC-1", 35,
                "2026-2027", 1, List.of(), "13,20", "11,90", "12e / 35",
                "1 demi-journée", "Encouragements", "succes", false,
                "bulletin-1AC-1-Adam-Benali-2026-2027-S1.pdf");

        notesLina = List.of(
                new Object[]{"Mathématiques", "Devoir n°2", LocalDate.of(2026, 12, 10), new BigDecimal("16.00")},
                new Object[]{"Physique-Chimie", "Devoir n°2", LocalDate.of(2026, 12, 9), new BigDecimal("15.00")},
                new Object[]{"Français", "Devoir n°2", LocalDate.of(2026, 12, 8), new BigDecimal("13.50")}
        );

        // Les enfants sont renvoyés dans un autre ordre pour vérifier le tri par identifiant.
        lenient().when(anneeScolaireRepository.findByActiveTrue()).thenReturn(Optional.of(annee));
        lenient().when(bulletinService.enfantsDuParent(compteParent))
                .thenReturn(List.of(selectionAdam, selectionLina));
        lenient().when(bulletinService.bulletinPour(1L, compteParent)).thenReturn(bulletinLina);
        lenient().when(bulletinService.bulletinPour(11L, compteParent)).thenReturn(bulletinAdam);
        lenient().when(absenceRepository.compterParEleve(
                List.of(1L, 11L), annee.getDateDebut(), annee.getDateFin()))
                .thenReturn(List.<Object[]>of(new Object[]{1L, 2L, 1L}, new Object[]{11L, 1L, 0L}));
        lenient().when(noteRepository.trouverDernieresNotesEleve(
                any(), any(), anyInt(), any(), any()))
                .thenReturn(notesLina);
    }

    private DashboardParentService service() {
        return new DashboardParentService(anneeScolaireRepository, bulletinService,
                absenceRepository, noteRepository, 1);
    }

    @Test
    void calcule_le_tableau_de_bord_parent_avec_les_bulletins_et_absences_de_ses_enfants() {
        TableauBordParentDto tableau = service().charger(compteParent);

        assertThat(tableau.getSousTitre()).isEqualTo("Suivi de vos enfants · Semestre 1");
        assertThat(tableau.getEnfants()).hasSize(2);
        assertThat(tableau.getEnfants()).extracting(EnfantDashboardDto::getPrenom)
                .containsExactly("Lina", "Adam");

        EnfantDashboardDto lina = tableau.getEnfants().get(0);
        assertThat(lina.getEleveId()).isEqualTo(1L);
        assertThat(lina.getNomComplet()).isEqualTo("Lina Benali");
        assertThat(lina.getInitiales()).isEqualTo("LB");
        assertThat(lina.getCouleurAvatar()).isEqualTo("vert");
        assertThat(lina.getClasseNom()).isEqualTo("3AC-2");
        assertThat(lina.getNiveauLibelle()).isEqualTo("Collège");
        assertThat(lina.getMoyenneGenerale()).isEqualTo("14,31");
        assertThat(lina.getRang()).isEqualTo("4e / 32");
        assertThat(lina.getRangParent()).isEqualTo("Rang 4e sur 32");
        assertThat(lina.getAbsencesTotal()).isEqualTo(2);
        assertThat(lina.getAbsencesJustifiees()).isEqualTo(1);
        assertThat(lina.getAbsencesNonJustifiees()).isEqualTo(1);
        assertThat(lina.getLibelleAbsenceNonJustifiee()).isEqualTo("1 absence non justifiée");
        assertThat(lina.getUrlBulletin()).isEqualTo("/parent/bulletins/1");

        EnfantDashboardDto adam = tableau.getEnfants().get(1);
        assertThat(adam.getNomComplet()).isEqualTo("Adam Benali");
        assertThat(adam.getInitiales()).isEqualTo("AB");
        assertThat(adam.getCouleurAvatar()).isEqualTo("sarcelle");
        assertThat(adam.getClasseNom()).isEqualTo("1AC-1");
        assertThat(adam.getNiveauLibelle()).isEqualTo("Collège");
        assertThat(adam.getMoyenneGenerale()).isEqualTo("13,20");
        assertThat(adam.getRang()).isEqualTo("12e / 35");
        assertThat(adam.getRangParent()).isEqualTo("Rang 12e sur 35");
        assertThat(adam.getAbsencesNonJustifiees()).isEqualTo(1);

        assertThat(tableau.getPrenomEnfant()).isEqualTo("Lina");
        assertThat(tableau.getTitreDernieresNotes()).isEqualTo("Dernières notes de Lina");
        assertThat(tableau.getUrlBulletin()).isEqualTo("/parent/bulletins/1");
        assertThat(tableau.getDernieresNotes()).hasSize(3);
        assertThat(tableau.getDernieresNotes()).extracting(DerniereNoteDto::getMatiere)
                .containsExactly("Mathématiques", "Physique-Chimie", "Français");
        assertThat(tableau.getDernieresNotes()).extracting(DerniereNoteDto::getEvaluation)
                .containsExactly("Devoir n°2", "Devoir n°2", "Devoir n°2");
        assertThat(tableau.getDernieresNotes()).extracting(DerniereNoteDto::getDate)
                .containsExactly("10 déc.", "9 déc.", "8 déc.");
        assertThat(tableau.getDernieresNotes()).extracting(DerniereNoteDto::getNote)
                .containsExactly("16", "15", "13,5");
        assertThat(tableau.getDernieresNotes()).extracting(DerniereNoteDto::getTypeBadge)
                .containsExactly("succes", "succes", "attention");

        verify(bulletinService).enfantsDuParent(compteParent);
        verify(bulletinService).bulletinPour(1L, compteParent);
        verify(bulletinService).bulletinPour(11L, compteParent);
        verify(absenceRepository).compterParEleve(List.of(1L, 11L),
                annee.getDateDebut(), annee.getDateFin());
        verify(noteRepository).trouverDernieresNotesEleve(1L, 1L, 1,
                StatutInscription.TRANSFERE, PageRequest.of(0, 3));
    }

    @Test
    void parent_sans_enfant_retourne_un_tableau_vide_sans_requete_de_notes_ni_d_absences() {
        when(bulletinService.enfantsDuParent(compteParent)).thenReturn(List.of());

        TableauBordParentDto tableau = service().charger(compteParent);

        assertThat(tableau.getSousTitre()).isEqualTo("Suivi de vos enfants · Semestre 1");
        assertThat(tableau.getEnfants()).isEmpty();
        assertThat(tableau.getPrenomEnfant()).isNull();
        assertThat(tableau.getTitreDernieresNotes()).isEqualTo("Dernières notes");
        assertThat(tableau.getUrlBulletin()).isNull();
        assertThat(tableau.getDernieresNotes()).isEmpty();
        verifyNoInteractions(absenceRepository, noteRepository);
    }

    @Test
    void refuse_les_autres_roles_avant_toute_lecture() {
        assertThatThrownBy(() -> service().charger(compte(10L, Role.ADMIN)))
                .isInstanceOf(AccesRefuseException.class);
        assertThatThrownBy(() -> service().charger(compte(2L, Role.ENSEIGNANT)))
                .isInstanceOf(AccesRefuseException.class);
        assertThatThrownBy(() -> service().charger(compte(3L, Role.ELEVE)))
                .isInstanceOf(AccesRefuseException.class);
        assertThatThrownBy(() -> service().charger(null))
                .isInstanceOf(AccesRefuseException.class);
        verifyNoInteractions(anneeScolaireRepository, bulletinService, absenceRepository, noteRepository);
    }

    @Test
    void refuse_si_le_parent_n_a_pas_de_profil_ou_d_annee_active() {
        when(bulletinService.enfantsDuParent(compteParent))
                .thenThrow(new AccesRefuseException("Profil parent introuvable."));
        assertThatThrownBy(() -> service().charger(compteParent))
                .isInstanceOf(AccesRefuseException.class)
                .hasMessage("Profil parent introuvable.");

        when(anneeScolaireRepository.findByActiveTrue()).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service().charger(compte(4L, Role.PARENT)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Aucune année scolaire active");
    }

    @Test
    void masque_le_rang_absent_et_pluralise_les_absences_non_justifiees() {
        EnfantDashboardDto sansRang = new EnfantDashboardDto(1L, "Benali", "Lina", "LB", "vert",
                "3AC-2", "Collège", "14,31", "– / 32", 0L, 0L, 0L);
        assertThat(sansRang.getRangParent()).isNull();
        assertThat(sansRang.getLibelleAbsenceNonJustifiee()).isNull();

        EnfantDashboardDto deuxAbsences = new EnfantDashboardDto(11L, "Benali", "Adam", "AB", "sarcelle",
                "TC-3", "Lycée", "13,20", "2e / 30", 3L, 1L, 2L);
        assertThat(deuxAbsences.getLibelleAbsenceNonJustifiee()).isEqualTo("2 absences non justifiées");
    }
}
