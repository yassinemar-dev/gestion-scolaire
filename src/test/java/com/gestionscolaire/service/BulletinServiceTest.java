package com.gestionscolaire.service;

import com.gestionscolaire.dto.BulletinDto;
import com.gestionscolaire.dto.LigneBulletinDto;
import com.gestionscolaire.dto.ListeBulletinsDto;
import com.gestionscolaire.dto.SelectionBulletinDto;
import com.gestionscolaire.entity.AnneeScolaire;
import com.gestionscolaire.entity.Appreciation;
import com.gestionscolaire.entity.Classe;
import com.gestionscolaire.entity.DecisionConseil;
import com.gestionscolaire.entity.Eleve;
import com.gestionscolaire.entity.Enseignant;
import com.gestionscolaire.entity.Enseignement;
import com.gestionscolaire.entity.Evaluation;
import com.gestionscolaire.entity.Inscription;
import com.gestionscolaire.entity.Matiere;
import com.gestionscolaire.entity.Note;
import com.gestionscolaire.entity.Parent;
import com.gestionscolaire.entity.Role;
import com.gestionscolaire.entity.StatutInscription;
import com.gestionscolaire.entity.Utilisateur;
import com.gestionscolaire.exception.AccesRefuseException;
import com.gestionscolaire.repository.AbsenceRepository;
import com.gestionscolaire.repository.AnneeScolaireRepository;
import com.gestionscolaire.repository.AppreciationRepository;
import com.gestionscolaire.repository.DecisionConseilRepository;
import com.gestionscolaire.repository.EleveRepository;
import com.gestionscolaire.repository.EnseignementRepository;
import com.gestionscolaire.repository.EvaluationRepository;
import com.gestionscolaire.repository.InscriptionRepository;
import com.gestionscolaire.repository.NoteRepository;
import com.gestionscolaire.repository.ParentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static com.gestionscolaire.support.TestFixtures.annee;
import static com.gestionscolaire.support.TestFixtures.appreciation;
import static com.gestionscolaire.support.TestFixtures.classe;
import static com.gestionscolaire.support.TestFixtures.compte;
import static com.gestionscolaire.support.TestFixtures.decision;
import static com.gestionscolaire.support.TestFixtures.eleve;
import static com.gestionscolaire.support.TestFixtures.enseignement;
import static com.gestionscolaire.support.TestFixtures.enseignant;
import static com.gestionscolaire.support.TestFixtures.evaluation;
import static com.gestionscolaire.support.TestFixtures.inscription;
import static com.gestionscolaire.support.TestFixtures.matiere;
import static com.gestionscolaire.support.TestFixtures.note;
import static com.gestionscolaire.support.TestFixtures.parent;
import static com.gestionscolaire.support.TestFixtures.utilisateur;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BulletinServiceTest {

    private static final String[] NOMS_MATIERES = {
            "Mathématiques", "Physique-Chimie", "Sciences de la vie et de la Terre",
            "Langue arabe", "Français", "Anglais", "Histoire-Géographie",
            "Éducation islamique", "Informatique"
    };
    private static final int[] COEFFICIENTS_MATIERES = {7, 5, 3, 4, 4, 2, 3, 2, 1};
    private static final String[] NOTES_LINA = {"16", "15", "14", "13", "13,5", "15,5", "9,5", "16", "17"};

    @Mock
    private AnneeScolaireRepository anneeScolaireRepository;
    @Mock
    private InscriptionRepository inscriptionRepository;
    @Mock
    private EleveRepository eleveRepository;
    @Mock
    private ParentRepository parentRepository;
    @Mock
    private EnseignementRepository enseignementRepository;
    @Mock
    private EvaluationRepository evaluationRepository;
    @Mock
    private NoteRepository noteRepository;
    @Mock
    private AbsenceRepository absenceRepository;
    @Mock
    private AppreciationRepository appreciationRepository;
    @Mock
    private DecisionConseilRepository decisionConseilRepository;

    private BulletinService service;
    private AnneeScolaire annee;
    private Classe classe;
    private Eleve lina;
    private Eleve eleve4;
    private Inscription inscriptionLina;
    private Inscription inscription4;
    private Inscription inscriptionTransferee;
    private List<Enseignement> enseignements;
    private List<Evaluation> evaluations;
    private List<Note> notes;

    @BeforeEach
    void initialiser() {
        annee = annee(1L);
        classe = classe(15L, "3AC-2", "3AC", annee);
        Utilisateur utilisateurEnseignant = utilisateur(2L, Role.ENSEIGNANT);
        Enseignant enseignant = enseignant(1L, utilisateurEnseignant);

        lina = eleve(1L, "Benali", "Lina", "R132056718", utilisateur(3L, Role.ELEVE));
        Eleve eleve2 = eleve(2L, "Idrissi", "Omar", "R134411093", utilisateur(4L, Role.ELEVE));
        Eleve eleve3 = eleve(3L, "El Amrani", "Salma", "R138204419", utilisateur(5L, Role.ELEVE));
        eleve4 = eleve(4L, "Fassi", "Yassine", "R136620871", utilisateur(6L, Role.ELEVE));
        Eleve eleve5 = eleve(5L, "Skalli", "Reda", "R133319874", utilisateur(7L, Role.ELEVE));

        inscriptionLina = inscription(1L, lina, classe, annee, StatutInscription.VALIDEE);
        Inscription inscription2 = inscription(2L, eleve2, classe, annee, StatutInscription.VALIDEE);
        Inscription inscription3 = inscription(3L, eleve3, classe, annee, StatutInscription.VALIDEE);
        inscription4 = inscription(4L, eleve4, classe, annee, StatutInscription.VALIDEE);
        inscriptionTransferee = inscription(5L, eleve5, classe, annee, StatutInscription.TRANSFERE);

        List<Inscription> roster = List.of(inscriptionLina, inscription2, inscription3, inscription4,
                inscriptionTransferee);
        enseignements = new ArrayList<>();
        evaluations = new ArrayList<>();
        notes = new ArrayList<>();
        List<Appreciation> appreciations = new ArrayList<>();

        long idNote = 1;
        for (int i = 0; i < 9; i++) {
            long matiereId = i + 1L;
            Matiere matiere = matiere(matiereId, NOMS_MATIERES[i], i + 1);
            Enseignement enseignement = enseignement(100L + i, enseignant, classe, matiere,
                    String.valueOf(COEFFICIENTS_MATIERES[i]));
            Evaluation devoir1 = evaluation(200L + i * 2L, enseignement, "Devoir n°1", 1,
                    LocalDate.of(2026, 11, 5), "1");
            Evaluation devoir2 = evaluation(201L + i * 2L, enseignement, "Devoir n°2", 1,
                    LocalDate.of(2026, 12, 10), "2");
            enseignements.add(enseignement);
            evaluations.add(devoir1);
            evaluations.add(devoir2);
            appreciations.add(appreciation(1L + i, lina, matiere, annee, 1, "Appréciation " + (i + 1)));

            inscrireNotes(notes, idNote, devoir1, devoir2, inscriptionLina, NOTES_LINA[i]);
            idNote += 2;
            inscrireNotes(notes, idNote, devoir1, devoir2, inscription2, "17");
            idNote += 2;
            inscrireNotes(notes, idNote, devoir1, devoir2, inscription3, "16");
            idNote += 2;
            inscrireNotes(notes, idNote, devoir1, devoir2, inscription4, "15");
            idNote += 2;
            inscrireNotes(notes, idNote, devoir1, devoir2, inscriptionTransferee, "20");
            idNote += 2;
        }

        Parent parentKhalid = parent(10L, "Khalid Benali", "k.benali@ibnkhaldoun.ma",
                utilisateur(8L, Role.PARENT));
        DecisionConseil decision = decision(1L, lina, annee, 1, "Tableau d'honneur");

        service = new BulletinService(anneeScolaireRepository, inscriptionRepository, eleveRepository,
                parentRepository, enseignementRepository, evaluationRepository, noteRepository,
                absenceRepository, appreciationRepository, decisionConseilRepository, 1);

        lenient().when(anneeScolaireRepository.findByActiveTrue()).thenReturn(Optional.of(annee));
        lenient().when(inscriptionRepository.trouverPourBulletin(1L, 1L)).thenReturn(Optional.of(inscriptionLina));
        lenient().when(inscriptionRepository.trouverPourSaisieNotes(15L, 1L)).thenReturn(roster);
        lenient().when(enseignementRepository.trouverParClassePourBulletin(15L)).thenReturn(enseignements);
        lenient().when(evaluationRepository.trouverParClasseEtSemestre(15L, 1)).thenReturn(evaluations);
        lenient().when(noteRepository.trouverPourBulletinClasse(15L, 1L, 1, StatutInscription.TRANSFERE))
                .thenReturn(notes);
        lenient().when(appreciationRepository.trouverPourBulletin(1L, 1L, 1)).thenReturn(appreciations);
        lenient().when(decisionConseilRepository.findByEleveIdAndAnneeScolaireIdAndSemestre(1L, 1L, 1))
                .thenReturn(Optional.of(decision));
        lenient().when(absenceRepository.countByEleveIdAndDateAbsenceBetween(1L, annee.getDateDebut(), annee.getDateFin()))
                .thenReturn(2L);
        lenient().when(eleveRepository.findByUtilisateurId(3L)).thenReturn(Optional.of(lina));
        lenient().when(parentRepository.compterLiensAvecEleve(4L, 1L)).thenReturn(1L);
        lenient().when(parentRepository.findByUtilisateurId(4L)).thenReturn(Optional.of(parentKhalid));
        lenient().when(inscriptionRepository.trouverEnfantsPourBulletins(10L, 1L))
                .thenReturn(List.of(inscriptionLina, inscription4));
    }

    private void inscrireNotes(List<Note> destination, long premierId, Evaluation devoir1,
                               Evaluation devoir2, Inscription inscription, String valeur) {
        destination.add(note(premierId, devoir1, inscription, valeur));
        destination.add(note(premierId + 1, devoir2, inscription, valeur));
    }

    @Test
    void calcule_le_bulletin_de_lina_14_31_avec_ponderation_et_exclut_le_transfere() {
        BulletinDto bulletin = service.bulletinPour(1L, compte(10L, Role.ADMIN));

        assertThat(bulletin.getMoyenneGenerale()).isEqualTo("14,31");
        assertThat(bulletin.getRang()).isEqualTo("4e / 4");
        assertThat(bulletin.getEffectif()).isEqualTo(4);
        assertThat(bulletin.getClasseEffectif()).isEqualTo("3AC-2 (4 élèves)");
        assertThat(bulletin.getAbsences()).isEqualTo("2 demi-journées");
        assertThat(bulletin.getDecision()).isEqualTo("Tableau d'honneur");
        assertThat(bulletin.getTypeBadgeDecision()).isEqualTo("succes");
        assertThat(bulletin.isProvisoire()).isFalse();
        assertThat(bulletin.getNomFichierPdf())
                .isEqualTo("bulletin-3AC-2-Lina-Benali-2026-2027-S1.pdf");
        assertThat(bulletin.getMatieres()).hasSize(9);
        assertThat(bulletin.getMatieres().get(0).getMatiere()).isEqualTo("Mathématiques");
        assertThat(bulletin.getMatieres().get(0).getCoefficient()).isEqualTo("7");
        assertThat(bulletin.getMatieres().get(0).getNote()).isEqualTo("16");
        assertThat(bulletin.getMatieres().get(0).getMoyenneClasse()).isEqualTo("16,0");
        assertThat(bulletin.getMatieres().get(0).getMinMax()).isEqualTo("15 – 17");
        assertThat(bulletin.getMatieres().get(0).getAppreciation()).isEqualTo("Appréciation 1");
        assertThat(bulletin.getMoyenneClasseGenerale()).isNotEqualTo("–");
    }

    @Test
    void ignore_une_evaluation_sans_note_au_lieu_de_la_compter_zero() {
        Note noteLinaDevoir1 = notes.stream()
                .filter(n -> n.getInscription().getId().equals(1L) && n.getEvaluation().getId().equals(200L))
                .findFirst().orElseThrow();
        noteLinaDevoir1.setValeur(BigDecimal.valueOf(10));
        List<Note> sansDevoir2 = notes.stream()
                .filter(n -> !(n.getInscription().getId().equals(1L) && n.getEvaluation().getId().equals(201L)))
                .toList();
        when(noteRepository.trouverPourBulletinClasse(15L, 1L, 1, StatutInscription.TRANSFERE))
                .thenReturn(sansDevoir2);

        BulletinDto bulletin = service.bulletinPour(1L, compte(10L, Role.ADMIN));

        assertThat(bulletin.getMatieres().get(0).getNote()).isEqualTo("10");
        assertThat(bulletin.getMoyenneGenerale()).isEqualTo("12,95");
    }

    @Test
    void une_matiere_sans_aucune_note_affiche_tiret_et_moyenne_provisoire() {
        List<Note> sansHistoire = notes.stream()
                .filter(n -> n.getEvaluation().getId() != 212L && n.getEvaluation().getId() != 213L)
                .toList();
        when(noteRepository.trouverPourBulletinClasse(15L, 1L, 1, StatutInscription.TRANSFERE))
                .thenReturn(sansHistoire);

        BulletinDto bulletin = service.bulletinPour(1L, compte(10L, Role.ADMIN));
        LigneBulletinDto histoire = bulletin.getMatieres().stream()
                .filter(l -> l.getMatiere().equals("Histoire-Géographie")).findFirst().orElseThrow();

        assertThat(histoire.getNote()).isEqualTo("–");
        assertThat(histoire.getMoyenneClasse()).isEqualTo("–");
        assertThat(histoire.getMinMax()).isEqualTo("–");
        assertThat(histoire.isProvisoire()).isTrue();
        assertThat(bulletin.isProvisoire()).isTrue();
        assertThat(bulletin.getMoyenneGenerale()).isEqualTo("14,82");
    }

    @Test
    void classe_sans_aucune_note_affiche_tiret_partout_sans_erreur() {
        when(noteRepository.trouverPourBulletinClasse(15L, 1L, 1, StatutInscription.TRANSFERE))
                .thenReturn(List.of());

        BulletinDto bulletin = service.bulletinPour(1L, compte(10L, Role.ADMIN));

        assertThat(bulletin.getMoyenneGenerale()).isEqualTo("–");
        assertThat(bulletin.getRang()).isEqualTo("– / 4");
        assertThat(bulletin.isAvecMoyenne()).isFalse();
        assertThat(bulletin.isProvisoire()).isTrue();
        assertThat(bulletin.getMatieres()).allSatisfy(ligne -> {
            assertThat(ligne.getNote()).isEqualTo("–");
            assertThat(ligne.getMoyenneClasse()).isEqualTo("–");
            assertThat(ligne.getMinMax()).isEqualTo("–");
            assertThat(ligne.isProvisoire()).isTrue();
        });
    }

    @Test
    void coefficient_d_evaluation_nul_est_ignore_sans_division_par_zero() {
        evaluations.stream()
                .filter(e -> e.getId().equals(200L) || e.getId().equals(201L))
                .forEach(e -> e.setCoefficient(BigDecimal.ZERO));

        BulletinDto bulletin = service.bulletinPour(1L, compte(10L, Role.ADMIN));

        assertThat(bulletin.getMatieres().get(0).getNote()).isEqualTo("–");
        assertThat(bulletin.getMatieres().get(0).isProvisoire()).isTrue();
        assertThat(bulletin.getMoyenneGenerale()).isEqualTo("13,81");
    }

    @Test
    void ex_aequo_obtiennent_le_meme_rang() {
        notes.stream().filter(n -> n.getInscription().getId().equals(1L))
                .forEach(n -> n.setValeur(new BigDecimal("15.00")));
        when(inscriptionRepository.trouverPourBulletin(4L, 1L)).thenReturn(Optional.of(inscription4));

        BulletinDto lina15 = service.bulletinPour(1L, compte(10L, Role.ADMIN));
        BulletinDto eleve4_15 = service.bulletinPour(4L, compte(10L, Role.ADMIN));

        assertThat(lina15.getMoyenneGenerale()).isEqualTo("15,00");
        assertThat(eleve4_15.getMoyenneGenerale()).isEqualTo("15,00");
        assertThat(lina15.getRang()).isEqualTo("3e / 4");
        assertThat(eleve4_15.getRang()).isEqualTo("3e / 4");
    }

    @Test
    void eleve_ne_consulte_que_son_propre_bulletin() {
        ComptePrincipal eleve = compte(3L, Role.ELEVE);

        assertThat(service.bulletinPour(1L, eleve)).isNotNull();
        assertThat(service.bulletinEleveConnecte(eleve).getNom()).isEqualTo("Benali");
        assertThatThrownBy(() -> service.bulletinPour(2L, eleve))
                .isInstanceOf(AccesRefuseException.class);
    }

    @Test
    void parent_ne_consulte_que_les_bulletins_de_ses_enfants() {
        ComptePrincipal parent = compte(4L, Role.PARENT);

        assertThat(service.bulletinPour(1L, parent)).isNotNull();
        assertThatThrownBy(() -> service.bulletinPour(2L, parent))
                .isInstanceOf(AccesRefuseException.class);
    }

    @Test
    void enseignant_et_role_inconnu_sont_refuses_sur_le_bulletin() {
        assertThatThrownBy(() -> service.bulletinPour(1L, compte(2L, Role.ENSEIGNANT)))
                .isInstanceOf(AccesRefuseException.class);
        assertThatThrownBy(() -> service.bulletinEleveConnecte(compte(2L, Role.ENSEIGNANT)))
                .isInstanceOf(AccesRefuseException.class);
        assertThatThrownBy(() -> service.bulletinPour(null, compte(10L, Role.ADMIN)))
                .isInstanceOf(AccesRefuseException.class);
    }

    @Test
    void parent_liste_ses_enfants_et_les_autres_roles_sont_refuses() {
        List<SelectionBulletinDto> enfants = service.enfantsDuParent(compte(4L, Role.PARENT));

        assertThat(enfants).extracting(SelectionBulletinDto::getPrenom)
                .containsExactly("Lina", "Yassine");
        assertThat(enfants).extracting(SelectionBulletinDto::getClasseNom)
                .containsOnly("3AC-2");
        assertThatThrownBy(() -> service.enfantsDuParent(compte(10L, Role.ADMIN)))
                .isInstanceOf(AccesRefuseException.class);
    }

    @Test
    void admin_liste_les_bulletins_avec_pagination() {
        PageRequest pageRequest = PageRequest.of(0, 10);
        when(inscriptionRepository.rechercherEleves(eq(1L), isNull(), isNull(), isNull(), eq(pageRequest)))
                .thenReturn(new PageImpl<>(List.of(inscriptionLina, inscription4), pageRequest, 23));

        ListeBulletinsDto resultat = service.listerPourAdmin("   ", 0);

        assertThat(resultat.getEleves()).hasSize(2);
        assertThat(resultat.getTotalElements()).isEqualTo(23);
        assertThat(resultat.getTotalPages()).isEqualTo(3);
        assertThat(resultat.getDebutFormate()).isEqualTo("1");
        assertThat(resultat.getFinFormate()).isEqualTo("10");
        assertThat(resultat.getTotalElementsFormate()).isEqualTo("23");
        assertThat(resultat.getPagination()).hasSize(3);
        assertThat(resultat.getQ()).isNull();
    }

    @Test
    void le_type_de_badge_de_decision_couvre_les_valeurs_metier() {
        when(decisionConseilRepository.findByEleveIdAndAnneeScolaireIdAndSemestre(1L, 1L, 1))
                .thenReturn(Optional.of(decision(2L, lina, annee, 1, "Avertissement travail")));
        assertThat(service.bulletinPour(1L, compte(10L, Role.ADMIN)).getTypeBadgeDecision()).isEqualTo("danger");

        when(decisionConseilRepository.findByEleveIdAndAnneeScolaireIdAndSemestre(1L, 1L, 1))
                .thenReturn(Optional.of(decision(3L, lina, annee, 1, "Doit poursuivre ses efforts")));
        assertThat(service.bulletinPour(1L, compte(10L, Role.ADMIN)).getTypeBadgeDecision()).isEqualTo("attention");

        when(decisionConseilRepository.findByEleveIdAndAnneeScolaireIdAndSemestre(1L, 1L, 1))
                .thenReturn(Optional.empty());
        BulletinDto sansDecision = service.bulletinPour(1L, compte(10L, Role.ADMIN));
        assertThat(sansDecision.getDecision()).isNull();
        assertThat(sansDecision.getTypeBadgeDecision()).isEqualTo("neutre");
    }
}
