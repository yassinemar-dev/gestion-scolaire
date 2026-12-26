package com.gestionscolaire.repository;

import com.gestionscolaire.dto.ParentNomDto;
import com.gestionscolaire.entity.Absence;
import com.gestionscolaire.entity.AnneeScolaire;
import com.gestionscolaire.entity.Appreciation;
import com.gestionscolaire.entity.Classe;
import com.gestionscolaire.entity.DecisionConseil;
import com.gestionscolaire.entity.DemiJournee;
import com.gestionscolaire.entity.Eleve;
import com.gestionscolaire.entity.Enseignant;
import com.gestionscolaire.entity.Enseignement;
import com.gestionscolaire.entity.Evaluation;
import com.gestionscolaire.entity.Inscription;
import com.gestionscolaire.entity.JourSemaine;
import com.gestionscolaire.entity.Matiere;
import com.gestionscolaire.entity.Note;
import com.gestionscolaire.entity.Parent;
import com.gestionscolaire.entity.Role;
import com.gestionscolaire.entity.Seance;
import com.gestionscolaire.entity.Sexe;
import com.gestionscolaire.entity.StatutInscription;
import com.gestionscolaire.entity.Utilisateur;
import com.gestionscolaire.support.AbstractMySqlTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class DonneesJpaTest extends AbstractMySqlTest {

    @Autowired private AnneeScolaireRepository anneeRepository;
    @Autowired private ClasseRepository classeRepository;
    @Autowired private MatiereRepository matiereRepository;
    @Autowired private UtilisateurRepository utilisateurRepository;
    @Autowired private EnseignantRepository enseignantRepository;
    @Autowired private EnseignementRepository enseignementRepository;
    @Autowired private EvaluationRepository evaluationRepository;
    @Autowired private EleveRepository eleveRepository;
    @Autowired private ParentRepository parentRepository;
    @Autowired private InscriptionRepository inscriptionRepository;
    @Autowired private NoteRepository noteRepository;
    @Autowired private AppreciationRepository appreciationRepository;
    @Autowired private DecisionConseilRepository decisionConseilRepository;
    @Autowired private AbsenceRepository absenceRepository;
    @Autowired private SeanceRepository seanceRepository;
    @Autowired private JdbcTemplate jdbcTemplate;

    private AnneeScolaire annee;
    private AnneeScolaire anneePrecedente;
    private Classe classe3ac2;
    private Classe classe1ac1;
    private Matiere maths;
    private Matiere physique;
    private Utilisateur utilisateurAdmin;
    private Utilisateur utilisateurEnseignant;
    private Utilisateur utilisateurEnseignant2;
    private Utilisateur utilisateurParent;
    private Enseignant enseignant;
    private Enseignant enseignant2;
    private Enseignement enseignementMath3ac2;
    private Enseignement enseignementPc3ac2;
    private Enseignement enseignementMath1ac1;
    private Evaluation math3ac2Devoir1;
    private Evaluation math3ac2Devoir2;
    private Evaluation math3ac2Semestre2;
    private Evaluation pc3ac2Devoir1;
    private Evaluation math1ac1Devoir1;
    private Eleve lina;
    private Eleve omar;
    private Eleve adam;
    private Eleve transfere;
    private Eleve enAttente;
    private Eleve incomplet;
    private Eleve sansInscription;
    private Parent parentKhalid;
    private Inscription inscriptionLina;
    private Inscription inscriptionOmar;
    private Inscription inscriptionAdam;
    private Inscription inscriptionTransferee;
    private Inscription inscriptionEnAttente;
    private Inscription inscriptionIncomplet;

    @BeforeEach
    void initialiser() {
        annee = anneeRepository.save(new AnneeScolaire("2026-2027", LocalDate.of(2026, 9, 1),
                LocalDate.of(2027, 6, 30), true));
        anneePrecedente = anneeRepository.save(new AnneeScolaire("2025-2026", LocalDate.of(2025, 9, 1),
                LocalDate.of(2026, 6, 30), false));
        classe3ac2 = classeRepository.save(new Classe("3AC-2", "3AC", annee));
        classe1ac1 = classeRepository.save(new Classe("1AC-1", "1AC", annee));
        maths = matiereRepository.save(new Matiere("Mathématiques", 1));
        physique = matiereRepository.save(new Matiere("Physique-Chimie", 2));

        utilisateurAdmin = utilisateurRepository.save(new Utilisateur("admin@test.ma", "$2a$10$hash",
                "Chraibi", "Nadia", Role.ADMIN, true));
        utilisateurEnseignant = utilisateurRepository.save(new Utilisateur("karim@test.ma", "$2a$10$hash",
                "Alaoui", "Karim", Role.ENSEIGNANT, true));
        utilisateurEnseignant2 = utilisateurRepository.save(new Utilisateur("autre.prof@test.ma", "$2a$10$hash",
                "Bennani", "Sara", Role.ENSEIGNANT, true));
        utilisateurParent = utilisateurRepository.save(new Utilisateur("khalid@test.ma", "$2a$10$hash",
                "Benali", "Khalid", Role.PARENT, true));
        Utilisateur utilisateurLina = utilisateurRepository.save(new Utilisateur(null, null,
                "Benali", "Lina", Role.ELEVE, false));
        Utilisateur utilisateurOmar = utilisateurRepository.save(new Utilisateur(null, null,
                "Idrissi", "Omar", Role.ELEVE, false));
        Utilisateur utilisateurAdam = utilisateurRepository.save(new Utilisateur(null, null,
                "Benali", "Adam", Role.ELEVE, false));
        Utilisateur utilisateurTransfere = utilisateurRepository.save(new Utilisateur(null, null,
                "Skalli", "Reda", Role.ELEVE, false));
        Utilisateur utilisateurEnAttente = utilisateurRepository.save(new Utilisateur(null, null,
                "Fassi", "Yassine", Role.ELEVE, false));
        Utilisateur utilisateurIncomplet = utilisateurRepository.save(new Utilisateur(null, null,
                "Lahlou", "Anas", Role.ELEVE, false));
        Utilisateur utilisateurSansInscription = utilisateurRepository.save(new Utilisateur(null, null,
                "Ziani", "Douae", Role.ELEVE, false));

        enseignant = enseignantRepository.save(new Enseignant("Alaoui", "Karim", utilisateurEnseignant));
        enseignant2 = enseignantRepository.save(new Enseignant("Bennani", "Sara", utilisateurEnseignant2));
        enseignementMath3ac2 = enseignementRepository.save(new Enseignement(enseignant, classe3ac2, maths,
                new BigDecimal("7")));
        enseignementPc3ac2 = enseignementRepository.save(new Enseignement(enseignant2, classe3ac2, physique,
                new BigDecimal("5")));
        enseignementMath1ac1 = enseignementRepository.save(new Enseignement(enseignant, classe1ac1, maths,
                new BigDecimal("7")));

        math3ac2Devoir1 = evaluationRepository.save(new Evaluation(enseignementMath3ac2, "Devoir n°1", 1,
                LocalDate.of(2026, 11, 5), BigDecimal.ONE));
        math3ac2Devoir2 = evaluationRepository.save(new Evaluation(enseignementMath3ac2, "Devoir n°2", 1,
                LocalDate.of(2026, 12, 10), new BigDecimal("2")));
        math3ac2Semestre2 = evaluationRepository.save(new Evaluation(enseignementMath3ac2, "Devoir n°1", 2,
                LocalDate.of(2027, 3, 10), BigDecimal.ONE));
        pc3ac2Devoir1 = evaluationRepository.save(new Evaluation(enseignementPc3ac2, "Devoir n°1", 1,
                LocalDate.of(2026, 11, 4), BigDecimal.ONE));
        math1ac1Devoir1 = evaluationRepository.save(new Evaluation(enseignementMath1ac1, "Devoir n°1", 1,
                LocalDate.of(2026, 11, 5), BigDecimal.ONE));

        lina = eleveRepository.save(new Eleve("Benali", "Lina", LocalDate.of(2011, 5, 12),
                "R000000001", Sexe.FEMININ, utilisateurLina));
        omar = eleveRepository.save(new Eleve("Idrissi", "Omar", LocalDate.of(2011, 2, 18),
                "R000000002", Sexe.MASCULIN, utilisateurOmar));
        adam = eleveRepository.save(new Eleve("Benali", "Adam", LocalDate.of(2013, 7, 19),
                "R000000003", Sexe.MASCULIN, utilisateurAdam));
        transfere = eleveRepository.save(new Eleve("Skalli", "Reda", LocalDate.of(2010, 10, 11),
                "R000000005", Sexe.MASCULIN, utilisateurTransfere));
        enAttente = eleveRepository.save(new Eleve("Fassi", "Yassine", LocalDate.of(2012, 6, 21),
                "R000000006", Sexe.MASCULIN, utilisateurEnAttente));
        incomplet = eleveRepository.save(new Eleve("Lahlou", "Anas", LocalDate.of(2013, 1, 10),
                "R000000007", Sexe.MASCULIN, utilisateurIncomplet));
        sansInscription = eleveRepository.save(new Eleve("Ziani", "Douae", LocalDate.of(2013, 3, 3),
                "R000000004", Sexe.FEMININ, utilisateurSansInscription));

        parentKhalid = new Parent("Khalid Benali", "khalid@test.ma", utilisateurParent);
        parentKhalid.getEleves().add(lina);
        parentKhalid.getEleves().add(adam);
        parentKhalid = parentRepository.saveAndFlush(parentKhalid);

        inscriptionLina = inscriptionRepository.save(new Inscription(lina, classe3ac2, annee,
                LocalDate.of(2026, 9, 7), StatutInscription.VALIDEE));
        inscriptionOmar = inscriptionRepository.save(new Inscription(omar, classe3ac2, annee,
                LocalDate.of(2026, 9, 7), StatutInscription.VALIDEE));
        inscriptionAdam = inscriptionRepository.save(new Inscription(adam, classe1ac1, annee,
                LocalDate.of(2026, 9, 7), StatutInscription.VALIDEE));
        inscriptionTransferee = inscriptionRepository.save(new Inscription(transfere, classe3ac2, annee,
                LocalDate.of(2026, 9, 7), StatutInscription.TRANSFERE));
        inscriptionEnAttente = inscriptionRepository.save(new Inscription(enAttente, classe3ac2, annee,
                LocalDate.of(2026, 12, 10), StatutInscription.EN_ATTENTE));
        inscriptionIncomplet = inscriptionRepository.save(new Inscription(incomplet, classe1ac1, annee,
                LocalDate.of(2026, 12, 12), StatutInscription.INCOMPLET));

        noteRepository.save(new Note(math3ac2Devoir1, inscriptionLina, new BigDecimal("16")));
        noteRepository.save(new Note(math3ac2Devoir1, inscriptionOmar, new BigDecimal("17")));
        noteRepository.save(new Note(math3ac2Devoir1, inscriptionTransferee, new BigDecimal("20")));
        noteRepository.save(new Note(math3ac2Devoir2, inscriptionLina, new BigDecimal("15")));
        noteRepository.save(new Note(math3ac2Devoir2, inscriptionOmar, new BigDecimal("12")));
        noteRepository.save(new Note(math3ac2Semestre2, inscriptionLina, new BigDecimal("18")));
        noteRepository.save(new Note(pc3ac2Devoir1, inscriptionLina, new BigDecimal("14")));
        noteRepository.save(new Note(math1ac1Devoir1, inscriptionAdam, new BigDecimal("13")));

        appreciationRepository.save(new Appreciation(lina, maths, annee, 1, "Excellent travail."));
        appreciationRepository.save(new Appreciation(lina, physique, annee, 1, "Très bon niveau."));
        appreciationRepository.save(new Appreciation(lina, maths, annee, 2, "Autre semestre."));
        appreciationRepository.save(new Appreciation(adam, maths, annee, 1, "Bon travail."));

        decisionConseilRepository.save(new DecisionConseil(lina, annee, 1, "Tableau d'honneur"));
        decisionConseilRepository.save(new DecisionConseil(lina, annee, 2, "Félicitations"));
        decisionConseilRepository.save(new DecisionConseil(adam, annee, 1, "Encouragements"));

        absenceRepository.save(new Absence(lina, LocalDate.of(2026, 12, 14), DemiJournee.MATIN,
                true, "Maladie"));
        absenceRepository.save(new Absence(lina, LocalDate.of(2026, 12, 14), DemiJournee.APRES_MIDI,
                false, null));
        absenceRepository.save(new Absence(omar, LocalDate.of(2026, 12, 14), DemiJournee.MATIN,
                false, null));

        seanceRepository.save(new Seance(enseignementMath3ac2, JourSemaine.LUNDI,
                LocalTime.of(8, 30), LocalTime.of(9, 30), "Salle 12"));
        seanceRepository.flush();
    }

    @Test
    void contrainte_email_unique_utilisateur_insensible_a_la_casse() {
        Utilisateur doublon = new Utilisateur("ADMIN@TEST.MA", "$2a$10$autre", "Autre", "Compte",
                Role.ELEVE, true);

        assertThatThrownBy(() -> utilisateurRepository.saveAndFlush(doublon))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void contrainte_compte_actif_exige_email_et_mot_de_passe() {
        Utilisateur actifIncomplet = new Utilisateur(null, null, "Sans", "Compte", Role.ELEVE, true);

        assertThatThrownBy(() -> utilisateurRepository.saveAndFlush(actifIncomplet))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void un_compte_inactif_peut_avoir_email_et_mot_de_passe_nuls() {
        Utilisateur inactif = utilisateurRepository.saveAndFlush(
                new Utilisateur(null, null, "Sans", "Compte", Role.ELEVE, false));

        assertThat(inactif.getId()).isNotNull();
        assertThat(inactif.getEmail()).isNull();
        assertThat(inactif.getMotDePasse()).isNull();
    }

    @Test
    void contrainte_role_utilisateur_valide() {
        assertThatThrownBy(() -> jdbcTemplate.update("""
                insert into utilisateur (email, mot_de_passe, nom, prenom, role, actif)
                values (?, ?, ?, ?, ?, ?)
                """, "invalide@test.ma", "$2a$10$hash", "Invalide", "Role", "INCONNU", true))
                .isInstanceOf(org.springframework.dao.DataAccessException.class)
                .hasMessageContaining("chk_utilisateur_role");
    }

    @Test
    void contrainte_code_massar_unique() {
        Utilisateur autre = utilisateurRepository.save(new Utilisateur(null, null,
                "Autre", "Eleve", Role.ELEVE, false));
        Eleve doublon = new Eleve("Autre", "Eleve", LocalDate.of(2011, 1, 1), "R000000001",
                Sexe.MASCULIN, autre);

        assertThatThrownBy(() -> eleveRepository.saveAndFlush(doublon))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void contrainte_unicite_inscription_eleve_annee() {
        Inscription doublon = new Inscription(lina, classe1ac1, annee,
                LocalDate.of(2026, 9, 8), StatutInscription.VALIDEE);

        assertThatThrownBy(() -> inscriptionRepository.saveAndFlush(doublon))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void contrainte_evaluation_unique_par_enseignement_libelle_semestre() {
        Evaluation doublon = new Evaluation(enseignementMath3ac2, "Devoir n°1", 1,
                LocalDate.of(2026, 11, 6), BigDecimal.ONE);

        assertThatThrownBy(() -> evaluationRepository.saveAndFlush(doublon))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void contrainte_note_entre_0_et_20() {
        Note horsBornes = new Note(math3ac2Devoir1, inscriptionEnAttente, new BigDecimal("20.01"));

        assertThatThrownBy(() -> noteRepository.saveAndFlush(horsBornes))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void contrainte_note_unique_par_evaluation_et_inscription() {
        Note doublon = new Note(math3ac2Devoir1, inscriptionLina, new BigDecimal("11"));

        assertThatThrownBy(() -> noteRepository.saveAndFlush(doublon))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void contrainte_email_unique_parent() {
        Utilisateur autreUtilisateur = utilisateurRepository.save(new Utilisateur(null, null,
                "Autre", "Parent", Role.PARENT, false));
        Parent doublon = new Parent("Autre Parent", parentKhalid.getEmail(), autreUtilisateur);

        assertThatThrownBy(() -> parentRepository.saveAndFlush(doublon))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void requetes_simples_des_repositories_de_reference() {
        assertThat(utilisateurRepository.findByEmailIgnoreCase("ADMIN@TEST.MA"))
                .contains(utilisateurAdmin);
        assertThat(anneeRepository.findByActiveTrue()).contains(annee);
        assertThat(anneeRepository.findByLibelle("2025-2026")).contains(anneePrecedente);
        assertThat(anneeRepository.findAllByOrderByDateDebutDesc())
                .extracting(AnneeScolaire::getLibelle).containsExactly("2026-2027", "2025-2026");
        assertThat(classeRepository.findByAnneeScolaireIdOrderByIdAsc(annee.getId()))
                .extracting(Classe::getNom).containsExactly("3AC-2", "1AC-1");
        assertThat(classeRepository.findByNomAndAnneeScolaireId("3AC-2", annee.getId())).contains(classe3ac2);
        assertThat(matiereRepository.findAllByOrderByOrdreAsc())
                .extracting(Matiere::getNom).containsExactly("Mathématiques", "Physique-Chimie");
        assertThat(enseignantRepository.findByUtilisateurId(utilisateurEnseignant.getId())).contains(enseignant);
        assertThat(eleveRepository.findByCodeMassarIgnoreCase("r000000001")).contains(lina);
        assertThat(eleveRepository.findByUtilisateurId(utilisateurEnseignant.getId())).isEmpty();
        assertThat(eleveRepository.verrouillerParId(lina.getId())).contains(lina);
        assertThat(parentRepository.findByEmailIgnoreCase("KHALID@TEST.MA")).contains(parentKhalid);
        assertThat(parentRepository.findByUtilisateurId(utilisateurParent.getId())).contains(parentKhalid);
        assertThat(parentRepository.findByElevesId(lina.getId())).containsExactly(parentKhalid);
        assertThat(inscriptionRepository.findByEleveIdAndAnneeScolaireId(lina.getId(), annee.getId()))
                .contains(inscriptionLina);
        assertThat(inscriptionRepository.findByClasseIdAndAnneeScolaireIdOrderByIdAsc(classe3ac2.getId(), annee.getId()))
                .containsExactly(inscriptionLina, inscriptionOmar, inscriptionTransferee, inscriptionEnAttente);
        assertThat(inscriptionRepository.findByAnneeScolaireId(annee.getId())).hasSize(6);
        assertThat(inscriptionRepository.countByAnneeScolaireId(annee.getId())).isEqualTo(6);
        assertThat(inscriptionRepository.findByAnneeScolaireId(anneePrecedente.getId())).isEmpty();
    }

    @Test
    void trouver_inscriptibles_exclut_validee_et_transferee_et_trie_par_nom() {
        List<Eleve> inscriptibles = eleveRepository.trouverInscriptibles(annee.getId(),
                List.of(StatutInscription.VALIDEE, StatutInscription.TRANSFERE));

        assertThat(inscriptibles).extracting(Eleve::getNom)
                .containsExactly("Fassi", "Lahlou", "Ziani");
        assertThat(inscriptibles).extracting(Eleve::getPrenom)
                .containsExactly("Yassine", "Anas", "Douae");
    }

    @Test
    void rechercher_eleves_filtre_par_texte_classe_statut_et_pagine() {
        PageRequest page0 = PageRequest.of(0, 10);
        Page<Inscription> benali = inscriptionRepository.rechercherEleves(
                annee.getId(), "benali", null, null, page0);
        assertThat(benali.getTotalElements()).isEqualTo(2);
        assertThat(benali.getContent()).extracting(i -> i.getEleve().getPrenom())
                .containsExactly("Lina", "Adam");
        assertThat(benali.getContent()).allMatch(i -> i.getClasse().getNom() != null);

        Page<Inscription> parCode = inscriptionRepository.rechercherEleves(
                annee.getId(), "r000000003", null, null, page0);
        assertThat(parCode.getContent()).extracting(i -> i.getEleve().getNom())
                .containsExactly("Benali");
        assertThat(parCode.getTotalElements()).isEqualTo(1);

        Page<Inscription> classeValidee = inscriptionRepository.rechercherEleves(
                annee.getId(), null, classe3ac2.getId(), StatutInscription.VALIDEE, page0);
        assertThat(classeValidee.getContent()).extracting(i -> i.getEleve().getPrenom())
                .containsExactly("Lina", "Omar");
        assertThat(classeValidee.getTotalElements()).isEqualTo(2);

        Page<Inscription> page1 = inscriptionRepository.rechercherEleves(
                annee.getId(), "benali", null, null, PageRequest.of(1, 1));
        assertThat(page1.getTotalElements()).isEqualTo(2);
        assertThat(page1.getTotalPages()).isEqualTo(2);
        assertThat(page1.getContent()).singleElement()
                .extracting(i -> i.getEleve().getPrenom()).isEqualTo("Adam");

        assertThat(inscriptionRepository.rechercherEleves(
                annee.getId(), "introuvable", null, null, page0).getTotalElements()).isZero();
    }

    @Test
    void rechercher_tous_eleves_et_recentes_respectent_filtres_et_ordre() {
        List<Inscription> tous = inscriptionRepository.rechercherTousEleves(
                annee.getId(), null, classe3ac2.getId(), StatutInscription.VALIDEE);
        assertThat(tous).extracting(i -> i.getEleve().getPrenom()).containsExactly("Lina", "Omar");
        assertThat(tous).allMatch(i -> i.getClasse().getNom().equals("3AC-2"));

        List<Inscription> recentes = inscriptionRepository.rechercherRecentes(PageRequest.of(0, 3));
        assertThat(recentes).extracting(i -> i.getEleve().getNom())
                .containsExactly("Lahlou", "Fassi", "Benali");
        assertThat(recentes).allMatch(i -> i.getEleve().getNom() != null && i.getClasse().getNom() != null);
    }

    @Test
    void trouver_pour_saisie_notes_et_bulletin_avec_relations_chargees() {
        List<Inscription> roster = inscriptionRepository.trouverPourSaisieNotes(classe3ac2.getId(), annee.getId());
        assertThat(roster).extracting(i -> i.getEleve().getPrenom())
                .containsExactly("Lina", "Omar", "Reda", "Yassine");

        Inscription bulletinLina = inscriptionRepository.trouverPourBulletin(lina.getId(), annee.getId())
                .orElseThrow();
        assertThat(bulletinLina.getClasse().getNom()).isEqualTo("3AC-2");
        assertThat(bulletinLina.getAnneeScolaire().getLibelle()).isEqualTo("2026-2027");
        assertThat(bulletinLina.getEleve().getCodeMassar()).isEqualTo("R000000001");
        assertThat(inscriptionRepository.trouverPourBulletin(sansInscription.getId(), annee.getId())).isEmpty();
    }

    @Test
    void trouver_enfants_pour_bulletins_et_liens_parent() {
        List<Inscription> enfants = inscriptionRepository.trouverEnfantsPourBulletins(
                parentKhalid.getId(), annee.getId());

        assertThat(enfants).extracting(i -> i.getEleve().getPrenom()).containsExactly("Adam", "Lina");
        assertThat(enfants).extracting(i -> i.getClasse().getNom()).containsExactly("1AC-1", "3AC-2");
        assertThat(parentRepository.compterLiensAvecEleve(utilisateurParent.getId(), lina.getId())).isEqualTo(1);
        assertThat(parentRepository.compterLiensAvecEleve(utilisateurParent.getId(), adam.getId())).isEqualTo(1);
        assertThat(parentRepository.compterLiensAvecEleve(utilisateurParent.getId(), omar.getId())).isZero();
        assertThat(parentRepository.compterLiensAvecEleve(utilisateurAdmin.getId(), lina.getId())).isZero();

        List<ParentNomDto> noms = parentRepository.trouverNomsParEleveIds(
                List.of(lina.getId(), adam.getId(), omar.getId()));
        assertThat(noms).extracting(ParentNomDto::getNomComplet).containsOnly("Khalid Benali");
        assertThat(noms).extracting(ParentNomDto::getEleveId)
                .containsExactlyInAnyOrder(lina.getId(), adam.getId());
    }

    @Test
    void enseignement_et_evaluation_filtrent_par_annee_classe_enseignant_et_semestre() {
        assertThat(enseignementRepository.findByClasseIdAndMatiereId(classe3ac2.getId(), maths.getId()))
                .contains(enseignementMath3ac2);
        assertThat(enseignementRepository.findByClasseIdOrderByMatiereOrdreAsc(classe3ac2.getId()))
                .extracting(e -> e.getMatiere().getNom()).containsExactly("Mathématiques", "Physique-Chimie");
        assertThat(enseignementRepository.findByEnseignantIdOrderByIdAsc(enseignant2.getId()))
                .containsExactly(enseignementPc3ac2);

        List<Enseignement> tous = enseignementRepository.trouverPourSaisie(annee.getId(), null);
        assertThat(tous).hasSize(3);
        assertThat(tous).extracting(e -> e.getClasse().getNom())
                .containsExactly("3AC-2", "3AC-2", "1AC-1");
        assertThat(tous).extracting(e -> e.getMatiere().getNom())
                .containsExactly("Mathématiques", "Physique-Chimie", "Mathématiques");
        assertThat(enseignementRepository.trouverPourSaisie(annee.getId(), enseignant.getId()))
                .extracting(e -> e.getClasse().getNom()).containsExactly("3AC-2", "1AC-1");
        assertThat(enseignementRepository.trouverPourSaisie(annee.getId(), enseignant2.getId()))
                .extracting(e -> e.getMatiere().getNom()).containsExactly("Physique-Chimie");
        assertThat(enseignementRepository.trouverPourSaisie(anneePrecedente.getId(), null)).isEmpty();

        List<Enseignement> bulletin = enseignementRepository.trouverParClassePourBulletin(classe3ac2.getId());
        assertThat(bulletin).extracting(e -> e.getMatiere().getNom())
                .containsExactly("Mathématiques", "Physique-Chimie");
        assertThat(enseignementRepository.trouverMatieresParEnseignantId(enseignant.getId()))
                .extracting(Matiere::getNom).containsExactly("Mathématiques");
        assertThat(enseignementRepository.trouverMatieresParEnseignantId(enseignant2.getId()))
                .extracting(Matiere::getNom).containsExactly("Physique-Chimie");

        assertThat(evaluationRepository.findByEnseignementIdAndSemestreOrderByDateEvaluationAscIdAsc(
                enseignementMath3ac2.getId(), 1)).containsExactly(math3ac2Devoir1, math3ac2Devoir2);
        assertThat(evaluationRepository.findByEnseignementIdAndLibelleAndSemestre(
                enseignementMath3ac2.getId(), "Devoir n°2", 1)).contains(math3ac2Devoir2);
        assertThat(evaluationRepository.trouverParClasseEtSemestre(classe3ac2.getId(), 1))
                .extracting(Evaluation::getId)
                .containsExactly(math3ac2Devoir1.getId(), math3ac2Devoir2.getId(), pc3ac2Devoir1.getId());
        assertThat(evaluationRepository.trouverParClasseEtSemestre(classe3ac2.getId(), 2))
                .extracting(Evaluation::getId).containsExactly(math3ac2Semestre2.getId());
        assertThat(evaluationRepository.verrouillerParId(math3ac2Devoir1.getId())).contains(math3ac2Devoir1);
    }

    @Test
    void notes_sont_filtrees_par_evaluation_inscription_classe_et_semestre() {
        assertThat(noteRepository.findByEvaluationId(math3ac2Devoir1.getId())).hasSize(3);
        assertThat(noteRepository.findByEvaluationIdAndInscriptionId(math3ac2Devoir1.getId(), inscriptionLina.getId()))
                .isPresent().get()
                .satisfies(note -> assertThat(note.getValeur()).isEqualByComparingTo("16"));
        assertThat(noteRepository.findByInscriptionId(inscriptionLina.getId())).hasSize(4);
        assertThat(noteRepository.existsByInscriptionId(inscriptionLina.getId())).isTrue();
        assertThat(noteRepository.existsByInscriptionId(inscriptionEnAttente.getId())).isFalse();

        List<Note> parEvaluation = noteRepository.trouverParEvaluation(math3ac2Devoir1.getId());
        assertThat(parEvaluation).hasSize(3);
        assertThat(parEvaluation).extracting(n -> n.getInscription().getEleve().getPrenom())
                .containsExactlyInAnyOrder("Lina", "Omar", "Reda");
        assertThat(parEvaluation).allMatch(n -> n.getEvaluation().getEnseignement().getId()
                .equals(enseignementMath3ac2.getId()));

        List<Note> bulletin = noteRepository.trouverPourBulletinClasse(classe3ac2.getId(), annee.getId(), 1,
                StatutInscription.TRANSFERE);
        assertThat(bulletin).hasSize(5);
        assertThat(bulletin).extracting(n -> n.getInscription().getEleve().getPrenom())
                .containsOnly("Lina", "Omar");
        assertThat(bulletin).extracting(Note::getValeur)
                .doesNotContain(new BigDecimal("20.00"));
    }

    @Test
    void appreciations_decisions_absences_et_seances_sont_filtrees() {
        assertThat(appreciationRepository.findByEleveIdAndMatiereIdAndAnneeScolaireIdAndSemestre(
                lina.getId(), maths.getId(), annee.getId(), 1)).isPresent();
        assertThat(appreciationRepository.findByEleveIdAndAnneeScolaireIdAndSemestre(
                lina.getId(), annee.getId(), 1)).hasSize(2);

        List<Appreciation> appreciations = appreciationRepository.trouverPourBulletin(
                lina.getId(), annee.getId(), 1);
        assertThat(appreciations).extracting(a -> a.getMatiere().getNom())
                .containsExactlyInAnyOrder("Mathématiques", "Physique-Chimie");
        assertThat(appreciations).extracting(Appreciation::getTexte)
                .containsExactlyInAnyOrder("Excellent travail.", "Très bon niveau.");
        assertThat(appreciationRepository.trouverPourBulletin(lina.getId(), annee.getId(), 2)).hasSize(1);

        assertThat(decisionConseilRepository.findByEleveIdAndAnneeScolaireIdAndSemestre(
                lina.getId(), annee.getId(), 1)).get().extracting(DecisionConseil::getDecision)
                .isEqualTo("Tableau d'honneur");
        assertThat(decisionConseilRepository.findByEleveIdAndAnneeScolaireIdAndSemestre(
                omar.getId(), annee.getId(), 1)).isEmpty();

        assertThat(absenceRepository.countByDateAbsence(LocalDate.of(2026, 12, 14))).isEqualTo(3);
        assertThat(absenceRepository.countByEleveIdAndDateAbsenceBetween(
                lina.getId(), LocalDate.of(2026, 9, 1), LocalDate.of(2027, 6, 30))).isEqualTo(2);
        List<Absence> absencesLina = absenceRepository.findByEleveIdAndDateAbsenceBetweenOrderByDateAbsenceDesc(
                lina.getId(), LocalDate.of(2026, 12, 14), LocalDate.of(2026, 12, 14));
        assertThat(absencesLina).extracting(Absence::getDemiJournee)
                .containsExactlyInAnyOrder(DemiJournee.MATIN, DemiJournee.APRES_MIDI);
        assertThat(absenceRepository.findByEleveIdAndDateAbsenceBetweenOrderByDateAbsenceDesc(
                omar.getId(), LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 2))).isEmpty();

        assertThat(seanceRepository.findByEnseignementClasseIdAndJourOrderByHeureDebutAsc(
                classe3ac2.getId(), JourSemaine.LUNDI)).hasSize(1)
                .first().extracting(Seance::getSalle).isEqualTo("Salle 12");
        assertThat(seanceRepository.findByEnseignementEnseignantIdAndJourOrderByHeureDebutAsc(
                enseignant.getId(), JourSemaine.LUNDI)).hasSize(1);
        assertThat(seanceRepository.findByEnseignementClasseIdAndJourOrderByHeureDebutAsc(
                classe3ac2.getId(), JourSemaine.MARDI)).isEmpty();
    }

    @Test
    void contrainte_note_negative_et_statut_inscription_invalide() {
        Note negative = new Note(math3ac2Devoir1, inscriptionEnAttente, new BigDecimal("-0.01"));
        assertThatThrownBy(() -> noteRepository.saveAndFlush(negative))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void contrainte_message_expediteur_et_destinataire_differents() {
        assertThatThrownBy(() -> jdbcTemplate.update("""
                insert into message (expediteur_id, destinataire_id, objet, contenu, date_envoi, lu)
                values (?, ?, ?, ?, ?, ?)
                """, utilisateurAdmin.getId(), utilisateurAdmin.getId(), "Objet", "Contenu",
                LocalDateTime.of(2026, 12, 14, 10, 0), false))
                .isInstanceOf(org.springframework.dao.DataAccessException.class)
                .hasMessageContaining("ck_message_destinataires");
    }

    @Test
    void compter_classes_et_effectifs_par_niveau() {
        List<Object[]> lignes = classeRepository.compterClassesEtEffectifsParNiveau(annee.getId());

        assertThat(lignes).hasSize(2);
        for (Object[] ligne : lignes) {
            String niveau = (String) ligne[0];
            long nbClasses = ((Number) ligne[1]).longValue();
            long effectif = ((Number) ligne[2]).longValue();
            if ("3AC".equals(niveau)) {
                assertThat(nbClasses).isEqualTo(1);
                assertThat(effectif).isEqualTo(4);
            } else {
                assertThat(niveau).isEqualTo("1AC");
                assertThat(nbClasses).isEqualTo(1);
                assertThat(effectif).isEqualTo(2);
            }
        }
    }

    @Test
    void trouver_evaluations_avec_notes_manquantes_hors_transferes_et_semestre() {
        List<Object[]> lignes = evaluationRepository.trouverEvaluationsAvecNotesManquantes(
                annee.getId(), 1, LocalDate.of(2026, 12, 14), StatutInscription.TRANSFERE);

        assertThat(lignes).hasSize(4);
        Object[] premiere = lignes.get(0);
        assertThat(premiere[0]).isEqualTo(math3ac2Devoir2.getId());
        assertThat(premiere[1]).isEqualTo("Devoir n°2");
        assertThat(premiere[2]).isEqualTo(LocalDate.of(2026, 12, 10));
        assertThat(premiere[3]).isEqualTo("3AC-2");
        assertThat(premiere[4]).isEqualTo("Mathématiques");
        assertThat(((Number) premiere[5]).longValue()).isEqualTo(1);
        assertThat(lignes).extracting(ligne -> ((Number) ligne[5]).longValue())
                .containsExactly(1L, 1L, 1L, 2L);
        assertThat(lignes).extracting(ligne -> ligne[0]).doesNotContain(math3ac2Semestre2.getId());
        assertThat(evaluationRepository.trouverEvaluationsAvecNotesManquantes(
                annee.getId(), 1, LocalDate.of(2026, 11, 3), StatutInscription.TRANSFERE)).isEmpty();
    }

    @Test
    void compter_inscriptions_sans_parent() {
        assertThat(inscriptionRepository.compterInscriptionsSansParent(annee.getId())).isEqualTo(4);
        assertThat(inscriptionRepository.compterInscriptionsSansParent(anneePrecedente.getId())).isZero();
    }

    @Test
    void compter_effectifs_par_classe_enseignant_hors_transferes() {
        List<Object[]> lignes = inscriptionRepository.compterEffectifsParClasseEnseignant(
                annee.getId(), enseignant.getId(), StatutInscription.TRANSFERE);
        Map<Long, Long> parClasse = new HashMap<>();
        for (Object[] ligne : lignes) {
            parClasse.put(((Number) ligne[0]).longValue(), ((Number) ligne[1]).longValue());
        }
        assertThat(parClasse).containsEntry(classe3ac2.getId(), 3L)
                .containsEntry(classe1ac1.getId(), 2L)
                .hasSize(2);

        List<Object[]> autres = inscriptionRepository.compterEffectifsParClasseEnseignant(
                annee.getId(), enseignant2.getId(), StatutInscription.TRANSFERE);
        assertThat(autres).hasSize(1);
        assertThat(((Number) autres.get(0)[0]).longValue()).isEqualTo(classe3ac2.getId());
        assertThat(((Number) autres.get(0)[1]).longValue()).isEqualTo(3L);
        assertThat(inscriptionRepository.compterEffectifsParClasseEnseignant(
                anneePrecedente.getId(), enseignant.getId(), StatutInscription.TRANSFERE)).isEmpty();
    }

    @Test
    void trouver_evaluations_pour_enseignant_et_semestre_avec_relations() {
        List<Evaluation> evaluations = evaluationRepository.trouverPourEnseignantEtSemestre(
                annee.getId(), enseignant.getId(), 1);

        assertThat(evaluations).extracting(Evaluation::getId)
                .containsExactly(math3ac2Devoir1.getId(), math1ac1Devoir1.getId(), math3ac2Devoir2.getId());
        assertThat(evaluations).extracting(e -> e.getEnseignement().getClasse().getNom())
                .containsExactly("3AC-2", "1AC-1", "3AC-2");
        assertThat(evaluations).allMatch(e -> e.getEnseignement().getMatiere().getNom().equals("Mathématiques"));
        assertThat(evaluations).extracting(Evaluation::getId).doesNotContain(
                math3ac2Semestre2.getId(), pc3ac2Devoir1.getId());

        List<Evaluation> autres = evaluationRepository.trouverPourEnseignantEtSemestre(
                annee.getId(), enseignant2.getId(), 1);
        assertThat(autres).extracting(Evaluation::getId).containsExactly(pc3ac2Devoir1.getId());
        assertThat(evaluationRepository.trouverPourEnseignantEtSemestre(
                anneePrecedente.getId(), enseignant.getId(), 1)).isEmpty();
    }

    @Test
    void trouver_notes_par_evaluation_et_inscription_enseignant_hors_transferes() {
        List<Object[]> lignes = noteRepository.trouverNotesParEvaluationEtInscriptionEnseignant(
                annee.getId(), enseignant.getId(), 1, StatutInscription.TRANSFERE);
        Map<String, BigDecimal> parEvaluationEtInscription = new HashMap<>();
        for (Object[] ligne : lignes) {
            parEvaluationEtInscription.put(
                    ((Number) ligne[0]).longValue() + "/" + ((Number) ligne[1]).longValue(),
                    ((BigDecimal) ligne[2]).stripTrailingZeros());
        }

        assertThat(parEvaluationEtInscription).hasSize(5)
                .containsEntry(math3ac2Devoir1.getId() + "/" + inscriptionLina.getId(), new BigDecimal("16"))
                .containsEntry(math3ac2Devoir1.getId() + "/" + inscriptionOmar.getId(), new BigDecimal("17"))
                .containsEntry(math3ac2Devoir2.getId() + "/" + inscriptionLina.getId(), new BigDecimal("15"))
                .containsEntry(math3ac2Devoir2.getId() + "/" + inscriptionOmar.getId(), new BigDecimal("12"))
                .containsEntry(math1ac1Devoir1.getId() + "/" + inscriptionAdam.getId(), new BigDecimal("13"));
        assertThat(parEvaluationEtInscription).doesNotContainKeys(
                math3ac2Devoir1.getId() + "/" + inscriptionTransferee.getId(),
                pc3ac2Devoir1.getId() + "/" + inscriptionLina.getId(),
                math3ac2Semestre2.getId() + "/" + inscriptionLina.getId());

        List<Object[]> autres = noteRepository.trouverNotesParEvaluationEtInscriptionEnseignant(
                annee.getId(), enseignant2.getId(), 1, StatutInscription.TRANSFERE);
        assertThat(autres).hasSize(1);
        assertThat(((Number) autres.get(0)[0]).longValue()).isEqualTo(pc3ac2Devoir1.getId());
        assertThat(((Number) autres.get(0)[1]).longValue()).isEqualTo(inscriptionLina.getId());
        assertThat((BigDecimal) autres.get(0)[2]).isEqualByComparingTo("14");
        assertThat(noteRepository.trouverNotesParEvaluationEtInscriptionEnseignant(
                anneePrecedente.getId(), enseignant.getId(), 1, StatutInscription.TRANSFERE)).isEmpty();
    }

    @Test
    void trouver_seances_enseignant_et_jour_avec_relations() {
        List<Seance> seances = seanceRepository.trouverPourEnseignantEtJour(
                annee.getId(), enseignant.getId(), JourSemaine.LUNDI);

        assertThat(seances).hasSize(1);
        Seance seance = seances.get(0);
        assertThat(seance.getSalle()).isEqualTo("Salle 12");
        assertThat(seance.getHeureDebut()).isEqualTo(LocalTime.of(8, 30));
        assertThat(seance.getHeureFin()).isEqualTo(LocalTime.of(9, 30));
        assertThat(seance.getEnseignement().getClasse().getNom()).isEqualTo("3AC-2");
        assertThat(seance.getEnseignement().getMatiere().getNom()).isEqualTo("Mathématiques");
        assertThat(seanceRepository.trouverPourEnseignantEtJour(
                annee.getId(), enseignant.getId(), JourSemaine.MARDI)).isEmpty();
        assertThat(seanceRepository.trouverPourEnseignantEtJour(
                annee.getId(), enseignant2.getId(), JourSemaine.LUNDI)).isEmpty();
        assertThat(seanceRepository.trouverPourEnseignantEtJour(
                anneePrecedente.getId(), enseignant.getId(), JourSemaine.LUNDI)).isEmpty();
    }

    @Test
    void trouver_inscription_active_par_utilisateur() {
        Optional<Inscription> inscriptionActive = inscriptionRepository.trouverActiveParUtilisateurId(
                lina.getUtilisateur().getId());
        assertThat(inscriptionActive).isPresent();
        assertThat(inscriptionActive.get().getId()).isEqualTo(inscriptionLina.getId());
        assertThat(inscriptionActive.get().getClasse().getNom()).isEqualTo("3AC-2");
        assertThat(inscriptionRepository.trouverActiveParUtilisateurId(
                utilisateurParent.getId())).isEmpty();
    }

    @Test
    void compter_absences_et_justifiees_par_eleve() {
        List<Object[]> lignes = absenceRepository.compterParEleve(
                List.of(lina.getId(), omar.getId(), adam.getId()),
                annee.getDateDebut(), annee.getDateFin());
        Map<Long, long[]> parEleve = new HashMap<>();
        for (Object[] ligne : lignes) {
            parEleve.put(((Number) ligne[0]).longValue(), new long[]{
                    ((Number) ligne[1]).longValue(),
                    ligne[2] == null ? 0L : ((Number) ligne[2]).longValue()
            });
        }
        assertThat(parEleve).containsOnlyKeys(lina.getId(), omar.getId());
        assertThat(parEleve.get(lina.getId())).containsExactly(2L, 1L);
        assertThat(parEleve.get(omar.getId())).containsExactly(1L, 0L);
        assertThat(absenceRepository.compterParEleve(List.of(),
                annee.getDateDebut(), annee.getDateFin())).isEmpty();
        assertThat(absenceRepository.compterParEleve(List.of(lina.getId()),
                anneePrecedente.getDateDebut(), anneePrecedente.getDateFin())).isEmpty();
    }

    @Test
    void trouver_prochaines_evaluations_eleve_dans_sa_classe_et_son_semestre() {
        Evaluation futur3ac2 = evaluationRepository.save(new Evaluation(enseignementMath3ac2, "Devoir n°3", 1,
                LocalDate.of(2026, 12, 15), new BigDecimal("2")));
        Evaluation futur1ac1 = evaluationRepository.save(new Evaluation(enseignementMath1ac1, "Devoir n°3", 1,
                LocalDate.of(2026, 12, 16), new BigDecimal("2")));
        evaluationRepository.save(new Evaluation(enseignementMath3ac2, "Devoir n°4", 2,
                LocalDate.of(2026, 12, 17), new BigDecimal("2")));

        List<Evaluation> pourLina = evaluationRepository.trouverProchainsPourEleve(
                annee.getId(), lina.getId(), 1, LocalDate.of(2026, 12, 14),
                StatutInscription.TRANSFERE, PageRequest.of(0, 2));
        assertThat(pourLina).extracting(Evaluation::getId).containsExactly(futur3ac2.getId());
        assertThat(pourLina.get(0).getEnseignement().getMatiere().getNom()).isEqualTo("Mathématiques");
        assertThat(pourLina.get(0).getEnseignement().getClasse().getNom()).isEqualTo("3AC-2");

        assertThat(evaluationRepository.trouverProchainsPourEleve(
                annee.getId(), adam.getId(), 1, LocalDate.of(2026, 12, 14),
                StatutInscription.TRANSFERE, PageRequest.of(0, 2)))
                .extracting(Evaluation::getId).containsExactly(futur1ac1.getId());
        assertThat(evaluationRepository.trouverProchainsPourEleve(
                annee.getId(), lina.getId(), 1, LocalDate.of(2026, 12, 15),
                StatutInscription.TRANSFERE, PageRequest.of(0, 2))).isEmpty();
        assertThat(evaluationRepository.trouverProchainsPourEleve(
                anneePrecedente.getId(), lina.getId(), 1, LocalDate.of(2026, 12, 14),
                StatutInscription.TRANSFERE, PageRequest.of(0, 2))).isEmpty();
        assertThat(evaluationRepository.trouverProchainsPourEleve(
                annee.getId(), sansInscription.getId(), 1, LocalDate.of(2026, 12, 14),
                StatutInscription.TRANSFERE, PageRequest.of(0, 2))).isEmpty();
    }

    @Test
    void trouver_dernieres_notes_eleve_ordonnees_et_limitees() {
        List<Object[]> pourLina = noteRepository.trouverDernieresNotesEleve(
                lina.getId(), annee.getId(), 1, StatutInscription.TRANSFERE, PageRequest.of(0, 4));

        assertThat(pourLina).hasSize(3);
        assertThat(pourLina).extracting(ligne -> (String) ligne[0])
                .containsExactly("Mathématiques", "Mathématiques", "Physique-Chimie");
        assertThat(pourLina).extracting(ligne -> (String) ligne[1])
                .containsExactly("Devoir n°2", "Devoir n°1", "Devoir n°1");
        assertThat(pourLina).extracting(ligne -> (LocalDate) ligne[2])
                .containsExactly(LocalDate.of(2026, 12, 10), LocalDate.of(2026, 11, 5),
                        LocalDate.of(2026, 11, 4));
        assertThat(pourLina).extracting(ligne -> (BigDecimal) ligne[3])
                .containsExactly(new BigDecimal("15.00"), new BigDecimal("16.00"),
                        new BigDecimal("14.00"));

        List<Object[]> deuxDernieres = noteRepository.trouverDernieresNotesEleve(
                lina.getId(), annee.getId(), 1, StatutInscription.TRANSFERE, PageRequest.of(0, 2));
        assertThat(deuxDernieres).hasSize(2);
        assertThat((BigDecimal) deuxDernieres.get(0)[3]).isEqualByComparingTo("15");
        assertThat((BigDecimal) deuxDernieres.get(1)[3]).isEqualByComparingTo("16");

        assertThat(noteRepository.trouverDernieresNotesEleve(
                omar.getId(), annee.getId(), 1, StatutInscription.TRANSFERE, PageRequest.of(0, 10)))
                .hasSize(2);
        assertThat(noteRepository.trouverDernieresNotesEleve(
                adam.getId(), annee.getId(), 1, StatutInscription.TRANSFERE, PageRequest.of(0, 10)))
                .hasSize(1);
        assertThat(noteRepository.trouverDernieresNotesEleve(
                lina.getId(), annee.getId(), 2, StatutInscription.TRANSFERE, PageRequest.of(0, 10)))
                .hasSize(1);
        assertThat(noteRepository.trouverDernieresNotesEleve(
                lina.getId(), anneePrecedente.getId(), 1, StatutInscription.TRANSFERE,
                PageRequest.of(0, 10))).isEmpty();
    }

    @Test
    void trouver_seances_eleve_et_jour() {
        List<Seance> pourLina = seanceRepository.trouverPourEleveEtJour(
                annee.getId(), lina.getId(), JourSemaine.LUNDI, StatutInscription.TRANSFERE);
        assertThat(pourLina).hasSize(1);
        assertThat(pourLina.get(0).getEnseignement().getMatiere().getNom()).isEqualTo("Mathématiques");
        assertThat(pourLina.get(0).getEnseignement().getClasse().getNom()).isEqualTo("3AC-2");
        assertThat(pourLina.get(0).getSalle()).isEqualTo("Salle 12");

        assertThat(seanceRepository.trouverPourEleveEtJour(
                annee.getId(), adam.getId(), JourSemaine.LUNDI, StatutInscription.TRANSFERE)).isEmpty();
        assertThat(seanceRepository.trouverPourEleveEtJour(
                annee.getId(), lina.getId(), JourSemaine.MARDI, StatutInscription.TRANSFERE)).isEmpty();
        assertThat(seanceRepository.trouverPourEleveEtJour(
                anneePrecedente.getId(), lina.getId(), JourSemaine.LUNDI, StatutInscription.TRANSFERE)).isEmpty();
    }
}
