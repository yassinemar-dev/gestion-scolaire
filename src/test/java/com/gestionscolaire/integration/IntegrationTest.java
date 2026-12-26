package com.gestionscolaire.integration;

import com.gestionscolaire.dto.BulletinDto;
import com.gestionscolaire.dto.CoursJourDto;
import com.gestionscolaire.dto.DerniereNoteDto;
import com.gestionscolaire.dto.EnfantDashboardDto;
import com.gestionscolaire.dto.EleveFormulaireDto;
import com.gestionscolaire.dto.NotesPageDto;
import com.gestionscolaire.dto.ProgressionClasseDto;
import com.gestionscolaire.dto.TableauBordAdminDto;
import com.gestionscolaire.dto.TableauBordEleveDto;
import com.gestionscolaire.dto.TableauBordEnseignantDto;
import com.gestionscolaire.dto.TableauBordParentDto;
import com.gestionscolaire.entity.Absence;
import com.gestionscolaire.entity.AnneeScolaire;
import com.gestionscolaire.entity.Classe;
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
import com.gestionscolaire.exception.RegleMetierException;
import com.gestionscolaire.repository.AbsenceRepository;
import com.gestionscolaire.repository.AnneeScolaireRepository;
import com.gestionscolaire.repository.ClasseRepository;
import com.gestionscolaire.repository.EleveRepository;
import com.gestionscolaire.repository.EnseignantRepository;
import com.gestionscolaire.repository.EnseignementRepository;
import com.gestionscolaire.repository.EvaluationRepository;
import com.gestionscolaire.repository.InscriptionRepository;
import com.gestionscolaire.repository.MatiereRepository;
import com.gestionscolaire.repository.NoteRepository;
import com.gestionscolaire.repository.ParentRepository;
import com.gestionscolaire.repository.SeanceRepository;
import com.gestionscolaire.repository.UtilisateurRepository;
import com.gestionscolaire.service.BulletinService;
import com.gestionscolaire.service.ComptePrincipal;
import com.gestionscolaire.service.EleveService;
import com.gestionscolaire.service.InscriptionService;
import com.gestionscolaire.service.SaisieNotesService;
import com.gestionscolaire.support.AbstractMySqlTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static com.gestionscolaire.support.TestFixtures.decimal;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest(properties = {
        "app.demo.effectif-2025-2026=3",
        "app.demo.cloture-saisie-notes=2027-01-23"
})
@AutoConfigureMockMvc
@ActiveProfiles("test")
class IntegrationTest extends AbstractMySqlTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private JdbcTemplate jdbcTemplate;
    @Autowired private PasswordEncoder passwordEncoder;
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
    @Autowired private AbsenceRepository absenceRepository;
    @Autowired private SeanceRepository seanceRepository;
    @Autowired private EleveService eleveService;
    @Autowired private InscriptionService inscriptionService;
    @Autowired private SaisieNotesService saisieNotesService;
    @Autowired private BulletinService bulletinService;

    @BeforeEach
    void viderLaBase() {
        List<String> tables = List.of(
                "message", "note", "appreciation", "decision_conseil", "absence", "seance",
                "parent_eleve", "evaluation", "enseignement", "inscription", "parent", "eleve",
                "enseignant", "utilisateur", "matiere", "classe", "annee_scolaire");
        for (String table : tables) {
            jdbcTemplate.update("DELETE FROM " + table);
        }
    }

    private AnneeScolaire creerAnneeActive() {
        return anneeRepository.save(new AnneeScolaire("2026-2027", LocalDate.of(2026, 9, 1),
                LocalDate.of(2027, 6, 30), true));
    }

    private Classe creerClasse(String nom, String niveau, AnneeScolaire annee) {
        return classeRepository.save(new Classe(nom, niveau, annee));
    }

    private Matiere creerMatiere(String nom, int ordre) {
        return matiereRepository.save(new Matiere(nom, ordre));
    }

    private Utilisateur creerUtilisateur(String email, String nom, String prenom, Role role, boolean actif) {
        String motDePasse = actif ? passwordEncoder.encode("Secret-2026!") : null;
        return utilisateurRepository.save(new Utilisateur(email, motDePasse, nom, prenom, role, actif));
    }

    private Eleve creerEleve(String nom, String prenom, String codeMassar, Utilisateur compte) {
        return eleveRepository.save(new Eleve(nom, prenom, LocalDate.of(2011, 5, 12), codeMassar,
                Sexe.MASCULIN, compte));
    }

    private Enseignant creerEnseignant(String nom, String prenom, Utilisateur compte) {
        return enseignantRepository.save(new Enseignant(nom, prenom, compte));
    }

    private Inscription inscrire(Eleve eleve, Classe classe, AnneeScolaire annee, StatutInscription statut) {
        return inscriptionRepository.save(new Inscription(eleve, classe, annee,
                LocalDate.of(2026, 9, 7), statut));
    }

    private record ContexteNotes(AnneeScolaire annee, Classe classe, Matiere matiere, Enseignant enseignant,
                                 Enseignement enseignement, Evaluation evaluation, Eleve lina, Eleve omar,
                                 Utilisateur linaUtilisateur, Utilisateur adminUtilisateur,
                                 Inscription inscriptionLina, Inscription inscriptionOmar,
                                 ComptePrincipal admin, ComptePrincipal eleveLina) {
    }

    private ContexteNotes creerContexteNotes() {
        AnneeScolaire annee = creerAnneeActive();
        Classe classe = creerClasse("3AC-2", "3AC", annee);
        Matiere matiere = creerMatiere("Mathématiques", 1);
        Utilisateur enseignantUtilisateur = creerUtilisateur("prof.notes@it.ma", "Alaoui", "Karim",
                Role.ENSEIGNANT, true);
        Enseignant enseignant = creerEnseignant("Alaoui", "Karim", enseignantUtilisateur);
        Enseignement enseignement = enseignementRepository.save(new Enseignement(enseignant, classe, matiere,
                new BigDecimal("7")));
        Evaluation evaluation = evaluationRepository.save(new Evaluation(enseignement, "Devoir n°2", 1,
                LocalDate.of(2026, 12, 10), new BigDecimal("2")));

        Utilisateur linaUtilisateur = creerUtilisateur("lina.it@it.ma", "Benali", "Lina", Role.ELEVE, true);
        Utilisateur omarUtilisateur = creerUtilisateur("omar.it@it.ma", "Idrissi", "Omar", Role.ELEVE, true);
        Eleve lina = creerEleve("Benali", "Lina", "R132056718", linaUtilisateur);
        Eleve omar = creerEleve("Idrissi", "Omar", "R134411093", omarUtilisateur);
        Inscription inscriptionLina = inscrire(lina, classe, annee, StatutInscription.VALIDEE);
        Inscription inscriptionOmar = inscrire(omar, classe, annee, StatutInscription.VALIDEE);

        Utilisateur adminUtilisateur = creerUtilisateur("admin.it@it.ma", "Chraibi", "Nadia", Role.ADMIN, true);
        return new ContexteNotes(annee, classe, matiere, enseignant, enseignement, evaluation,
                lina, omar, linaUtilisateur, adminUtilisateur, inscriptionLina, inscriptionOmar,
                new ComptePrincipal(adminUtilisateur), new ComptePrincipal(linaUtilisateur));
    }

    @Test
    void ajouter_un_eleve_puis_l_inscrire_avec_les_ecrans_admin() throws Exception {
        AnneeScolaire annee = creerAnneeActive();
        Classe classe = creerClasse("3AC-2", "3AC", annee);
        Utilisateur adminUtilisateur = creerUtilisateur("admin.ajout@it.ma", "Chraibi", "Nadia",
                Role.ADMIN, true);
        ComptePrincipal admin = new ComptePrincipal(adminUtilisateur);

        mockMvc.perform(post("/admin/eleves").with(user(admin)).with(csrf())
                        .param("nom", "Integration").param("prenom", "Eleve")
                        .param("dateNaissance", "12/05/2011").param("codeMassar", "R900000001")
                        .param("sexe", "MASCULIN").param("niveau", "3AC")
                        .param("classeId", classe.getId().toString())
                        .param("parentNomComplet", "Parent Integration")
                        .param("parentEmail", "parent.integration@example.ma"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/eleves?q=R900000001"))
                .andExpect(flash().attributeExists("succes"));

        Eleve eleve = eleveRepository.findByCodeMassarIgnoreCase("R900000001").orElseThrow();
        Utilisateur eleveUtilisateur = utilisateurRepository.findById(eleve.getUtilisateur().getId()).orElseThrow();
        assertThat(eleveUtilisateur.getRole()).isEqualTo(Role.ELEVE);
        assertThat(eleveUtilisateur.isActif()).isFalse();
        assertThat(eleveUtilisateur.getEmail()).isNull();
        assertThat(eleveUtilisateur.getMotDePasse()).isNull();
        assertThat(eleveUtilisateur.getNom()).isEqualTo("Integration");
        assertThat(eleveUtilisateur.getPrenom()).isEqualTo("Eleve");

        Parent parent = parentRepository.findByEmailIgnoreCase("parent.integration@example.ma").orElseThrow();
        Utilisateur parentUtilisateur = utilisateurRepository
                .findById(parent.getUtilisateur().getId()).orElseThrow();
        assertThat(parent.getNomComplet()).isEqualTo("Parent Integration");
        assertThat(parentUtilisateur.getRole()).isEqualTo(Role.PARENT);
        assertThat(parentUtilisateur.isActif()).isFalse();
        assertThat(parentUtilisateur.getNom()).isEqualTo("Integration");
        assertThat(parentUtilisateur.getPrenom()).isEqualTo("Parent");
        assertThat(parentRepository.compterLiensAvecEleve(parentUtilisateur.getId(), eleve.getId()))
                .isEqualTo(1);

        Inscription inscription = inscriptionRepository
                .findByEleveIdAndAnneeScolaireId(eleve.getId(), annee.getId()).orElseThrow();
        assertThat(inscription.getStatut()).isEqualTo(StatutInscription.EN_ATTENTE);
        assertThat(inscription.getDateInscription()).isEqualTo(LocalDate.of(2026, 12, 14));
        assertThat(inscription.getClasse().getId()).isEqualTo(classe.getId());

        mockMvc.perform(post("/admin/inscriptions").with(user(admin)).with(csrf())
                        .param("eleveId", eleve.getId().toString())
                        .param("classeId", classe.getId().toString())
                        .param("anneeId", annee.getId().toString()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/inscriptions?annee=" + annee.getId()))
                .andExpect(flash().attribute("succes",
                        "L'inscription de Eleve Integration a été validée en 3AC-2 (2026-2027)."));

        Inscription validee = inscriptionRepository
                .findByEleveIdAndAnneeScolaireId(eleve.getId(), annee.getId()).orElseThrow();
        assertThat(validee.getStatut()).isEqualTo(StatutInscription.VALIDEE);
        assertThat(validee.getDateInscription()).isEqualTo(LocalDate.of(2026, 12, 14));
    }

    @Test
    void saisir_des_notes_puis_consulter_le_bulletin_et_le_pdf() throws Exception {
        ContexteNotes ctx = creerContexteNotes();

        mockMvc.perform(post("/admin/notes").with(user(ctx.admin())).with(csrf())
                        .param("classe", ctx.classe().getId().toString())
                        .param("matiere", ctx.matiere().getId().toString())
                        .param("evaluation", ctx.evaluation().getId().toString())
                        .param("note_" + ctx.inscriptionLina().getId(), "15,5")
                        .param("note_" + ctx.inscriptionOmar().getId(), "10"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/notes?classe=" + ctx.classe().getId()
                        + "&matiere=" + ctx.matiere().getId() + "&evaluation=" + ctx.evaluation().getId()))
                .andExpect(flash().attribute("succes",
                        "Notes enregistrées pour 3AC-2 – Devoir n°2 – S1."));

        List<Note> notes = noteRepository.trouverParEvaluation(ctx.evaluation().getId());
        assertThat(notes).hasSize(2);
        Map<Long, BigDecimal> valeurs = notes.stream()
                .collect(java.util.stream.Collectors.toMap(n -> n.getInscription().getId(), Note::getValeur));
        assertThat(valeurs.get(ctx.inscriptionLina().getId())).isEqualByComparingTo("15.50");
        assertThat(valeurs.get(ctx.inscriptionOmar().getId())).isEqualByComparingTo("10.00");

        mockMvc.perform(get("/eleve/bulletins").with(user(ctx.eleveLina())))
                .andExpect(status().isOk())
                .andExpect(view().name("bulletins/bulletin"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("15,50")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("1er / 2")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("12,8")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("10 – 15,5")));

        byte[] pdf = mockMvc.perform(get("/admin/bulletins/" + ctx.lina().getId() + "/pdf")
                        .with(user(ctx.admin())))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION,
                        org.hamcrest.Matchers.containsString("bulletin-3AC-2-Lina-Benali-2026-2027-S1.pdf")))
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(pdf).hasSizeGreaterThan(1000);
        assertThat(new String(pdf, 0, 4, java.nio.charset.StandardCharsets.ISO_8859_1)).isEqualTo("%PDF");
    }

    @Test
    void ajout_eleve_en_echec_rollback_toutes_les_ecritures() {
        AnneeScolaire annee = creerAnneeActive();
        Classe classe = creerClasse("3AC-2", "3AC", annee);
        long utilisateursAvant = utilisateurRepository.count();
        long elevesAvant = eleveRepository.count();
        long parentsAvant = parentRepository.count();
        long inscriptionsAvant = inscriptionRepository.count();

        EleveFormulaireDto formulaire = new EleveFormulaireDto();
        formulaire.setNom("Rollback");
        formulaire.setPrenom("Eleve");
        formulaire.setDateNaissance("12/05/2011");
        formulaire.setCodeMassar("R900000002");
        formulaire.setSexe("MASCULIN");
        formulaire.setNiveau("3AC");
        formulaire.setClasseId(classe.getId());
        formulaire.setParentNomComplet("Parent " + "x".repeat(200));
        formulaire.setParentEmail("rollback.parent@example.ma");

        assertThatThrownBy(() -> eleveService.ajouterEleve(formulaire))
                .isInstanceOf(DataAccessException.class);

        assertThat(utilisateurRepository.count()).isEqualTo(utilisateursAvant);
        assertThat(eleveRepository.count()).isEqualTo(elevesAvant);
        assertThat(parentRepository.count()).isEqualTo(parentsAvant);
        assertThat(inscriptionRepository.count()).isEqualTo(inscriptionsAvant);
    }

    @Test
    void double_clic_simultane_sur_la_saisie_des_notes_sans_doublon() throws Exception {
        ContexteNotes ctx = creerContexteNotes();
        Map<String, String> saisies = Map.of(
                ctx.inscriptionLina().getId().toString(), "12,5",
                ctx.inscriptionOmar().getId().toString(), "14");

        List<NotesPageDto> resultats = executerEnParallele(2, () ->
                saisieNotesService.enregistrer(ctx.classe().getId(), ctx.matiere().getId(),
                        ctx.evaluation().getId(), saisies, ctx.admin()));

        assertThat(resultats).hasSize(2).allSatisfy(resultat -> {
            assertThat(resultat.isEnregistrementEffectue()).isTrue();
            assertThat(resultat.isContientErreurs()).isFalse();
        });
        List<Note> notes = noteRepository.trouverParEvaluation(ctx.evaluation().getId());
        assertThat(notes).hasSize(2);
        Map<Long, BigDecimal> valeurs = notes.stream()
                .collect(java.util.stream.Collectors.toMap(n -> n.getInscription().getId(), Note::getValeur));
        assertThat(valeurs.get(ctx.inscriptionLina().getId())).isEqualByComparingTo("12.50");
        assertThat(valeurs.get(ctx.inscriptionOmar().getId())).isEqualByComparingTo("14.00");
    }

    @Test
    void double_clic_simultane_sur_une_inscription_cree_une_seule_inscription() throws Exception {
        AnneeScolaire annee = creerAnneeActive();
        Classe classe = creerClasse("3AC-2", "3AC", annee);
        Utilisateur compte = creerUtilisateur("eleve.double@it.ma", "Benali", "Lina", Role.ELEVE, true);
        Eleve eleve = creerEleve("Benali", "Lina", "R900000003", compte);

        CountDownLatch prets = new CountDownLatch(2);
        CountDownLatch depart = new CountDownLatch(1);
        ExecutorService executeur = Executors.newFixedThreadPool(2);
        List<Future<String>> futures = new ArrayList<>();
        try {
            for (int i = 0; i < 2; i++) {
                futures.add(executeur.submit(() -> {
                    prets.countDown();
                    depart.await(5, TimeUnit.SECONDS);
                    try {
                        inscriptionService.inscrire(eleve.getId(), classe.getId(), annee.getId());
                        return "OK";
                    } catch (RegleMetierException exception) {
                        return "REFUS";
                    }
                }));
            }
            assertThat(prets.await(5, TimeUnit.SECONDS)).isTrue();
            depart.countDown();
            int succes = 0;
            int refus = 0;
            for (Future<String> future : futures) {
                String resultat = future.get(15, TimeUnit.SECONDS);
                if ("OK".equals(resultat)) {
                    succes++;
                } else if ("REFUS".equals(resultat)) {
                    refus++;
                }
            }
            assertThat(succes).isEqualTo(1);
            assertThat(refus).isEqualTo(1);
        } finally {
            executeur.shutdownNow();
        }
        Inscription inscriptionCreee = inscriptionRepository
                .findByEleveIdAndAnneeScolaireId(eleve.getId(), annee.getId()).orElseThrow();
        assertThat(inscriptionCreee.getStatut()).isEqualTo(StatutInscription.VALIDEE);
    }

    @Test
    void note_invalide_ne_modifie_aucune_note_en_base() throws Exception {
        ContexteNotes ctx = creerContexteNotes();
        noteRepository.save(new Note(ctx.evaluation(), ctx.inscriptionLina(), new BigDecimal("10")));
        noteRepository.save(new Note(ctx.evaluation(), ctx.inscriptionOmar(), new BigDecimal("12")));

        mockMvc.perform(post("/admin/notes").with(user(ctx.admin())).with(csrf())
                        .param("classe", ctx.classe().getId().toString())
                        .param("matiere", ctx.matiere().getId().toString())
                        .param("evaluation", ctx.evaluation().getId().toString())
                        .param("note_" + ctx.inscriptionLina().getId(), "15")
                        .param("note_" + ctx.inscriptionOmar().getId(), "20,5"))
                .andExpect(status().isOk())
                .andExpect(view().name("notes/saisie"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString(
                        "La note ne peut pas dépasser 20.")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString(
                        "Certaines notes sont invalides")));

        List<Note> notes = noteRepository.trouverParEvaluation(ctx.evaluation().getId());
        assertThat(notes).hasSize(2);
        Map<Long, BigDecimal> valeurs = notes.stream()
                .collect(java.util.stream.Collectors.toMap(n -> n.getInscription().getId(), Note::getValeur));
        assertThat(valeurs.get(ctx.inscriptionLina().getId())).isEqualByComparingTo("10");
        assertThat(valeurs.get(ctx.inscriptionOmar().getId())).isEqualByComparingTo("12");
    }

    @Test
    void parent_et_enseignant_sont_limites_a_leur_perimetre_en_integration() throws Exception {
        AnneeScolaire annee = creerAnneeActive();
        Classe classeKarim = creerClasse("3AC-2", "3AC", annee);
        Classe classeAutre = creerClasse("1AC-1", "1AC", annee);
        Matiere maths = creerMatiere("Mathématiques", 1);

        Utilisateur karimUtilisateur = creerUtilisateur("karim.it@it.ma", "Alaoui", "Karim",
                Role.ENSEIGNANT, true);
        Enseignant karim = creerEnseignant("Alaoui", "Karim", karimUtilisateur);
        Enseignement enseignementKarim = enseignementRepository.save(new Enseignement(karim, classeKarim, maths,
                new BigDecimal("7")));
        Evaluation evaluationKarim = evaluationRepository.save(new Evaluation(enseignementKarim, "Devoir n°1", 1,
                LocalDate.of(2026, 11, 5), BigDecimal.ONE));

        Utilisateur autreProfUtilisateur = creerUtilisateur("autre.prof.it@it.ma", "Bennani", "Sara",
                Role.ENSEIGNANT, true);
        Enseignant autreProf = creerEnseignant("Bennani", "Sara", autreProfUtilisateur);
        Enseignement enseignementAutre = enseignementRepository.save(new Enseignement(autreProf, classeAutre, maths,
                new BigDecimal("7")));
        Evaluation evaluationAutre = evaluationRepository.save(new Evaluation(enseignementAutre, "Devoir n°1", 1,
                LocalDate.of(2026, 11, 5), BigDecimal.ONE));

        Utilisateur linaUtilisateur = creerUtilisateur("lina.perim@it.ma", "Benali", "Lina", Role.ELEVE, true);
        Utilisateur omarUtilisateur = creerUtilisateur("omar.perim@it.ma", "Idrissi", "Omar", Role.ELEVE, true);
        Utilisateur adamUtilisateur = creerUtilisateur("adam.perim@it.ma", "Benali", "Adam", Role.ELEVE, true);
        Eleve lina = creerEleve("Benali", "Lina", "R910000001", linaUtilisateur);
        Eleve omar = creerEleve("Idrissi", "Omar", "R910000002", omarUtilisateur);
        Eleve adam = creerEleve("Benali", "Adam", "R910000003", adamUtilisateur);
        Inscription inscriptionLina = inscrire(lina, classeKarim, annee, StatutInscription.VALIDEE);
        Inscription inscriptionOmar = inscrire(omar, classeKarim, annee, StatutInscription.VALIDEE);
        Inscription inscriptionAdam = inscrire(adam, classeAutre, annee, StatutInscription.VALIDEE);

        noteRepository.save(new Note(evaluationKarim, inscriptionLina, new BigDecimal("14")));
        noteRepository.save(new Note(evaluationKarim, inscriptionOmar, new BigDecimal("12")));
        noteRepository.save(new Note(evaluationAutre, inscriptionAdam, new BigDecimal("18")));

        Utilisateur parentUtilisateur = creerUtilisateur("parent.perim@it.ma", "Benali", "Khalid",
                Role.PARENT, true);
        Parent parent = new Parent("Khalid Benali", "parent.perim@it.ma", parentUtilisateur);
        parent.getEleves().add(lina);
        parent.getEleves().add(omar);
        parentRepository.saveAndFlush(parent);
        ComptePrincipal parentCompte = new ComptePrincipal(parentUtilisateur);
        ComptePrincipal karimCompte = new ComptePrincipal(karimUtilisateur);

        mockMvc.perform(get("/parent/bulletins").with(user(parentCompte)))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Lina Benali")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Omar Idrissi")))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("Adam Benali"))));

        mockMvc.perform(get("/parent/bulletins/" + lina.getId()).with(user(parentCompte)))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("14,00")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("1er / 2")));

        mockMvc.perform(get("/parent/bulletins/" + adam.getId()).with(user(parentCompte)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/parent/bulletins/" + adam.getId() + "/pdf").with(user(parentCompte)))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/enseignant/notes").with(user(karimCompte))
                        .param("classe", classeAutre.getId().toString())
                        .param("matiere", maths.getId().toString())
                        .param("evaluation", evaluationAutre.getId().toString()))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/enseignant/notes").with(user(karimCompte))
                        .param("classe", classeKarim.getId().toString())
                        .param("matiere", maths.getId().toString())
                        .param("evaluation", evaluationKarim.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(view().name("notes/saisie"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Lina")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Omar")));

        mockMvc.perform(get("/admin/bulletins").with(user(karimCompte)))
                .andExpect(status().isForbidden());
    }

    @Test
    void connexion_reelle_avec_bcrypt_redirige_vers_l_espace_du_role() throws Exception {
        Utilisateur admin = creerUtilisateur("login.admin@it.ma", "Chraibi", "Nadia", Role.ADMIN, true);
        Utilisateur enseignant = creerUtilisateur("login.prof@it.ma", "Alaoui", "Karim",
                Role.ENSEIGNANT, true);
        Utilisateur eleve = creerUtilisateur("login.eleve@it.ma", "Benali", "Lina", Role.ELEVE, true);
        Utilisateur parent = creerUtilisateur("login.parent@it.ma", "Benali", "Khalid", Role.PARENT, true);

        for (Map.Entry<Utilisateur, String> entree : Map.of(
                admin, "/admin", enseignant, "/enseignant", eleve, "/eleve", parent, "/parent").entrySet()) {
            mockMvc.perform(post("/login").with(csrf())
                            .param("email", entree.getKey().getEmail())
                            .param("password", "Secret-2026!"))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl(entree.getValue()));
        }

        mockMvc.perform(post("/login").with(csrf())
                        .param("email", "login.admin@it.ma")
                        .param("password", "mauvais"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?error"));
    }

    @Test
    void tableau_de_bord_admin_calcule_indicateurs_alertes_et_quatre_inscriptions() throws Exception {
        AnneeScolaire annee = creerAnneeActive();
        Classe classe3ac2 = creerClasse("3AC-2", "3AC", annee);
        Classe classe1ac1 = creerClasse("1AC-1", "1AC", annee);
        Matiere maths = creerMatiere("Mathématiques", 1);

        Utilisateur profUtilisateur = creerUtilisateur("prof.dash@it.ma", "Alaoui", "Karim",
                Role.ENSEIGNANT, true);
        Enseignant prof = creerEnseignant("Alaoui", "Karim", profUtilisateur);
        Enseignement enseignement = enseignementRepository.save(new Enseignement(prof, classe3ac2, maths,
                new BigDecimal("7")));
        Evaluation evaluation = evaluationRepository.save(new Evaluation(enseignement, "Devoir n°1", 1,
                LocalDate.of(2026, 12, 10), BigDecimal.ONE));
        Utilisateur adminUtilisateur = creerUtilisateur("admin.dash@it.ma", "Chraibi", "Nadia",
                Role.ADMIN, true);

        Utilisateur linaUtilisateur = creerUtilisateur("lina.dash@it.ma", "Benali", "Lina", Role.ELEVE, true);
        Utilisateur omarUtilisateur = creerUtilisateur("omar.dash@it.ma", "Idrissi", "Omar", Role.ELEVE, true);
        Utilisateur salmaUtilisateur = creerUtilisateur("salma.dash@it.ma", "El Amrani", "Salma",
                Role.ELEVE, true);
        Utilisateur anasUtilisateur = creerUtilisateur("anas.dash@it.ma", "Lahlou", "Anas", Role.ELEVE, true);
        Utilisateur hajarUtilisateur = creerUtilisateur("hajar.dash@it.ma", "Chraibi", "Hajar",
                Role.ELEVE, true);
        Eleve lina = creerEleve("Benali", "Lina", "R920000001", linaUtilisateur);
        Eleve omar = creerEleve("Idrissi", "Omar", "R920000002", omarUtilisateur);
        Eleve salma = creerEleve("El Amrani", "Salma", "R920000003", salmaUtilisateur);
        Eleve anas = creerEleve("Lahlou", "Anas", "R920000004", anasUtilisateur);
        Eleve hajar = creerEleve("Chraibi", "Hajar", "R920000005", hajarUtilisateur);

        Inscription inscriptionLina = inscriptionRepository.save(new Inscription(lina, classe3ac2, annee,
                LocalDate.of(2026, 12, 14), StatutInscription.VALIDEE));
        inscriptionRepository.save(new Inscription(omar, classe3ac2, annee,
                LocalDate.of(2026, 12, 13), StatutInscription.VALIDEE));
        inscriptionRepository.save(new Inscription(salma, classe3ac2, annee,
                LocalDate.of(2026, 12, 12), StatutInscription.EN_ATTENTE));
        inscriptionRepository.save(new Inscription(anas, classe1ac1, annee,
                LocalDate.of(2026, 12, 11), StatutInscription.INCOMPLET));
        inscriptionRepository.save(new Inscription(hajar, classe1ac1, annee,
                LocalDate.of(2026, 12, 10), StatutInscription.VALIDEE));

        noteRepository.save(new Note(evaluation, inscriptionLina, new BigDecimal("15")));
        absenceRepository.save(new Absence(lina, LocalDate.of(2026, 12, 14), DemiJournee.MATIN,
                true, "Maladie"));

        Utilisateur parentUtilisateur = creerUtilisateur("parent.dash@it.ma", "Benali", "Khalid",
                Role.PARENT, true);
        Parent parent = new Parent("Khalid Benali", "parent.dash@it.ma", parentUtilisateur);
        parent.getEleves().add(lina);
        parent.getEleves().add(omar);
        parent.getEleves().add(salma);
        parent.getEleves().add(hajar);
        parentRepository.saveAndFlush(parent);

        var resultat = mockMvc.perform(get("/admin").with(user(new ComptePrincipal(adminUtilisateur))))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/tableau-de-bord"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("+2 par rapport à 2025-2026")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("2 niveaux")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("20,0 % des élèves")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("height:67%")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("height:100%")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString(
                        "2 notes manquantes en Mathématiques, 3AC-2")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("1 dossier sans parent associé")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString(
                        "Clôture de la saisie des notes le 23 janvier")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Lina Benali")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Omar Idrissi")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Salma El Amrani")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Anas Lahlou")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Dossier incomplet")))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("Hajar Chraibi"))))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("href=\"/admin/eleves\"")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("+ Nouvelle inscription")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Tout voir")))
                .andReturn();

        TableauBordAdminDto tableau = (TableauBordAdminDto) resultat.getModelAndView()
                .getModel().get("tableauBord");
        assertThat(tableau.getElevesInscrits()).isEqualTo(5);
        assertThat(tableau.getEnseignants()).isEqualTo(1);
        assertThat(tableau.getClasses()).isEqualTo(2);
        assertThat(tableau.getAbsencesAujourdhui()).isEqualTo(1);
        assertThat(tableau.getEffectifsNiveaux()).extracting(e -> e.getNiveau() + ":" + e.getEffectif())
                .containsExactly("1AC:2", "3AC:3");
        assertThat(tableau.getDernieresInscriptions()).hasSize(4);
        assertThat(tableau.getDernieresInscriptions()).extracting(i -> i.getPrenom() + " " + i.getNom())
                .containsExactly("Lina Benali", "Omar Idrissi", "Salma El Amrani", "Anas Lahlou");
        assertThat(tableau.getAlertes()).hasSize(3);
    }

    @Test
    void tableau_de_bord_enseignant_limite_a_ses_classes_et_calcule_depuis_la_base() throws Exception {
        AnneeScolaire annee = creerAnneeActive();
        Classe classeKarim = creerClasse("3AC-2", "3AC", annee);
        Classe classeAutre = creerClasse("1AC-1", "1AC", annee);
        Matiere maths = creerMatiere("Mathématiques", 1);

        Utilisateur karimUtilisateur = creerUtilisateur("karim.dash@it.ma", "Alaoui", "Karim",
                Role.ENSEIGNANT, true);
        Enseignant karim = creerEnseignant("Alaoui", "Karim", karimUtilisateur);
        Enseignement enseignementKarim = enseignementRepository.save(new Enseignement(karim, classeKarim, maths,
                new BigDecimal("7")));
        Evaluation devoir1 = evaluationRepository.save(new Evaluation(enseignementKarim, "Devoir n°1", 1,
                LocalDate.of(2026, 11, 5), BigDecimal.ONE));
        Evaluation devoir2 = evaluationRepository.save(new Evaluation(enseignementKarim, "Devoir n°2", 1,
                LocalDate.of(2026, 12, 10), new BigDecimal("2")));

        Utilisateur autreProfUtilisateur = creerUtilisateur("autre.dash.prof@it.ma", "Bennani", "Sara",
                Role.ENSEIGNANT, true);
        Enseignant autreProf = creerEnseignant("Bennani", "Sara", autreProfUtilisateur);
        Enseignement enseignementAutre = enseignementRepository.save(new Enseignement(autreProf, classeAutre,
                maths, new BigDecimal("7")));
        Evaluation evaluationAutre = evaluationRepository.save(new Evaluation(enseignementAutre, "Devoir n°1", 1,
                LocalDate.of(2026, 11, 5), BigDecimal.ONE));

        Utilisateur linaUtilisateur = creerUtilisateur("lina.prof@it.ma", "Benali", "Lina", Role.ELEVE, true);
        Utilisateur omarUtilisateur = creerUtilisateur("omar.prof@it.ma", "Idrissi", "Omar", Role.ELEVE, true);
        Utilisateur adamUtilisateur = creerUtilisateur("adam.prof@it.ma", "Benali", "Adam", Role.ELEVE, true);
        Eleve lina = creerEleve("Benali", "Lina", "R930000001", linaUtilisateur);
        Eleve omar = creerEleve("Idrissi", "Omar", "R930000002", omarUtilisateur);
        Eleve adam = creerEleve("Benali", "Adam", "R930000003", adamUtilisateur);
        Inscription inscriptionLina = inscriptionRepository.save(new Inscription(lina, classeKarim, annee,
                LocalDate.of(2026, 9, 7), StatutInscription.VALIDEE));
        Inscription inscriptionOmar = inscriptionRepository.save(new Inscription(omar, classeKarim, annee,
                LocalDate.of(2026, 9, 7), StatutInscription.VALIDEE));
        Inscription inscriptionAdam = inscriptionRepository.save(new Inscription(adam, classeAutre, annee,
                LocalDate.of(2026, 9, 7), StatutInscription.VALIDEE));

        noteRepository.save(new Note(devoir1, inscriptionLina, new BigDecimal("10")));
        noteRepository.save(new Note(devoir1, inscriptionOmar, new BigDecimal("12")));
        noteRepository.save(new Note(devoir2, inscriptionLina, new BigDecimal("14")));
        noteRepository.save(new Note(evaluationAutre, inscriptionAdam, new BigDecimal("18")));

        seanceRepository.save(new Seance(enseignementKarim, JourSemaine.LUNDI,
                LocalTime.of(8, 30), LocalTime.of(9, 30), "Salle 12"));
        seanceRepository.save(new Seance(enseignementKarim, JourSemaine.LUNDI,
                LocalTime.of(14, 30), LocalTime.of(15, 30), "Salle 21"));
        seanceRepository.save(new Seance(enseignementAutre, JourSemaine.LUNDI,
                LocalTime.of(10, 30), LocalTime.of(11, 30), "Salle 07"));

        var resultat = mockMvc.perform(get("/enseignant")
                        .with(user(new ComptePrincipal(karimUtilisateur))))
                .andExpect(status().isOk())
                .andExpect(view().name("enseignant/tableau-de-bord"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Bonjour Karim")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString(
                        "Lundi 14 décembre 2026 · Mathématiques")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Devoir n°2 en cours")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("4,0 vs devoir n°1")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("2 séances")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Salle 12")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Salle 21")))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("Salle 07"))))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("width:50%")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("1/2")))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("1AC-1"))))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("Adam"))))
                .andReturn();

        TableauBordEnseignantDto tableau = (TableauBordEnseignantDto) resultat.getModelAndView()
                .getModel().get("tableauBord");
        assertThat(tableau.getMesClasses()).isEqualTo(1);
        assertThat(tableau.getListeClasses()).isEqualTo("3AC-2");
        assertThat(tableau.getElevesSuivis()).isEqualTo(2);
        assertThat(tableau.getEvaluationsASaisir()).isEqualTo(1);
        assertThat(tableau.getSousTitreEvaluations()).isEqualTo("Devoir n°2 en cours");
        assertThat(tableau.getMoyenneGenerale()).isEqualTo("14,0");
        assertThat(tableau.getComparaisonMoyenne()).isEqualTo("4,0 vs devoir n°1");
        assertThat(tableau.getTendanceMoyenne()).isEqualTo("hausse");
        assertThat(tableau.getTitreProgression()).isEqualTo("Saisie des notes – Devoir n°2");
        assertThat(tableau.getUrlSaisir()).isEqualTo("/enseignant/notes?classe=" + classeKarim.getId()
                + "&matiere=" + maths.getId() + "&evaluation=" + devoir2.getId());
        assertThat(tableau.getProgressions()).singleElement()
                .satisfies(progression -> {
                    assertThat(progression.getClasseNom()).isEqualTo("3AC-2");
                    assertThat(progression.getProgressionTexte()).isEqualTo("1/2");
                    assertThat(progression.getPourcentage()).isEqualTo(50);
                    assertThat(progression.getStyleBarre()).isEqualTo("encours");
                    assertThat(progression.getEvaluationId()).isEqualTo(devoir2.getId());
                });
        assertThat(tableau.getSeances()).extracting(s -> s.getHoraire() + " " + s.getClasse() + " " + s.getSalle())
                .containsExactly("08:30–09:30 3AC-2 Salle 12", "14:30–15:30 3AC-2 Salle 21");
    }

    @Test
    void tableau_de_bord_eleve_reutilise_le_bulletin_et_ses_donnees() throws Exception {
        AnneeScolaire annee = creerAnneeActive();
        Classe classe = creerClasse("3AC-2", "3AC", annee);
        Matiere maths = creerMatiere("Mathématiques", 1);
        Matiere physique = creerMatiere("Physique-Chimie", 2);
        Utilisateur profUtilisateur = creerUtilisateur("prof.eleve.dash@it.ma", "Alaoui", "Karim",
                Role.ENSEIGNANT, true);
        Enseignant prof = creerEnseignant("Alaoui", "Karim", profUtilisateur);
        Enseignement ensMath = enseignementRepository.save(new Enseignement(prof, classe, maths,
                new BigDecimal("7")));
        Enseignement ensPhysique = enseignementRepository.save(new Enseignement(prof, classe, physique,
                new BigDecimal("5")));
        Evaluation mathDevoir2 = evaluationRepository.save(new Evaluation(ensMath, "Devoir n°2", 1,
                LocalDate.of(2026, 12, 10), new BigDecimal("2")));
        Evaluation physiqueDevoir2 = evaluationRepository.save(new Evaluation(ensPhysique, "Devoir n°2", 1,
                LocalDate.of(2026, 12, 9), new BigDecimal("2")));
        evaluationRepository.save(new Evaluation(ensPhysique, "Devoir n°3", 1,
                LocalDate.of(2026, 12, 15), new BigDecimal("2")));

        Utilisateur linaUtilisateur = creerUtilisateur("lina.dash.eleve@it.ma", "Benali", "Lina",
                Role.ELEVE, true);
        Utilisateur omarUtilisateur = creerUtilisateur("omar.dash.eleve@it.ma", "Idrissi", "Omar",
                Role.ELEVE, true);
        Eleve lina = creerEleve("Benali", "Lina", "R930000101", linaUtilisateur);
        Eleve omar = creerEleve("Idrissi", "Omar", "R930000102", omarUtilisateur);
        Inscription inscriptionLina = inscrire(lina, classe, annee, StatutInscription.VALIDEE);
        Inscription inscriptionOmar = inscrire(omar, classe, annee, StatutInscription.VALIDEE);

        noteRepository.save(new Note(mathDevoir2, inscriptionLina, new BigDecimal("16")));
        noteRepository.save(new Note(physiqueDevoir2, inscriptionLina, new BigDecimal("15")));
        noteRepository.save(new Note(mathDevoir2, inscriptionOmar, new BigDecimal("10")));
        absenceRepository.save(new Absence(lina, LocalDate.of(2026, 12, 14), DemiJournee.MATIN,
                true, "Maladie"));
        absenceRepository.save(new Absence(lina, LocalDate.of(2026, 12, 14), DemiJournee.APRES_MIDI,
                false, null));
        seanceRepository.save(new Seance(ensMath, JourSemaine.LUNDI,
                LocalTime.of(8, 30), LocalTime.of(9, 30), "Salle 12"));
        seanceRepository.save(new Seance(ensPhysique, JourSemaine.LUNDI,
                LocalTime.of(14, 30), LocalTime.of(15, 30), "Labo 2"));

        ComptePrincipal compteLina = new ComptePrincipal(linaUtilisateur);
        BulletinDto bulletin = bulletinService.bulletinEleveConnecte(compteLina);

        var resultat = mockMvc.perform(get("/eleve").with(user(compteLina)))
                .andExpect(status().isOk())
                .andExpect(view().name("eleve/tableau-de-bord"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Bonjour Lina")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Élève · 3AC-2")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString(">LB<")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString(
                        "3AC-2 · Massar R930000101")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString(bulletin.getMoyenneGenerale())))
                .andExpect(content().string(org.hamcrest.Matchers.containsString(bulletin.getRang())))
                .andExpect(content().string(org.hamcrest.Matchers.containsString(
                        "demi-journées, dont 1 justifiée")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Physique-Chimie")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("mardi 15 décembre")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Mathématiques · Salle 12")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Physique-Chimie · Labo 2")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Voir mon bulletin")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString(
                        "href=\"/eleve/bulletins\"")))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("Omar"))))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("▲"))))
                .andReturn();

        TableauBordEleveDto tableau = (TableauBordEleveDto) resultat.getModelAndView()
                .getModel().get("tableauBord");
        assertThat(tableau.getMoyenneGenerale()).isEqualTo(bulletin.getMoyenneGenerale());
        assertThat(tableau.getRang()).isEqualTo(bulletin.getRang());
        assertThat(tableau.getEvolutionRang()).isNull();
        assertThat(tableau.getSousTitre()).isEqualTo("3AC-2 · Massar R930000101");
        assertThat(tableau.getAbsences()).isEqualTo("2");
        assertThat(tableau.getAbsencesDetail()).isEqualTo("demi-journées, dont 1 justifiée");
        assertThat(tableau.getProchainDevoirMatiere()).isEqualTo("Physique-Chimie");
        assertThat(tableau.getProchainDevoirDate()).isEqualTo("mardi 15 décembre");
        assertThat(tableau.getDernieresNotes()).extracting(DerniereNoteDto::getMatiere)
                .containsExactly("Mathématiques", "Physique-Chimie");
        assertThat(tableau.getCoursDuJour()).extracting(CoursJourDto::getHoraire)
                .containsExactly("08:30", "14:30");
        assertThat(tableau.getCoursDuJour()).extracting(CoursJourDto::getDetails)
                .containsExactly("Mathématiques · Salle 12", "Physique-Chimie · Labo 2");
    }

    @Test
    void tableau_de_bord_parent_limite_aux_enfants_et_reutilise_les_bulletins() throws Exception {
        AnneeScolaire annee = creerAnneeActive();
        Classe classeLina = creerClasse("3AC-2", "3AC", annee);
        Classe classeAdam = creerClasse("1AC-1", "1AC", annee);
        Matiere maths = creerMatiere("Mathématiques", 1);
        Matiere physique = creerMatiere("Physique-Chimie", 2);
        Utilisateur profUtilisateur = creerUtilisateur("prof.parent.dash@it.ma", "Alaoui", "Karim",
                Role.ENSEIGNANT, true);
        Enseignant prof = creerEnseignant("Alaoui", "Karim", profUtilisateur);
        Enseignement ensMathLina = enseignementRepository.save(new Enseignement(prof, classeLina, maths,
                new BigDecimal("7")));
        Enseignement ensPhysLina = enseignementRepository.save(new Enseignement(prof, classeLina, physique,
                new BigDecimal("5")));
        Enseignement ensMathAdam = enseignementRepository.save(new Enseignement(prof, classeAdam, maths,
                new BigDecimal("7")));
        Evaluation mathLina = evaluationRepository.save(new Evaluation(ensMathLina, "Devoir n°2", 1,
                LocalDate.of(2026, 12, 10), new BigDecimal("2")));
        Evaluation physiqueLina = evaluationRepository.save(new Evaluation(ensPhysLina, "Devoir n°2", 1,
                LocalDate.of(2026, 12, 9), new BigDecimal("2")));
        Evaluation mathAdam = evaluationRepository.save(new Evaluation(ensMathAdam, "Devoir n°2", 1,
                LocalDate.of(2026, 12, 8), new BigDecimal("2")));

        Utilisateur parentUtilisateur = creerUtilisateur("parent.dash.ep@it.ma", "Benali", "Khalid",
                Role.PARENT, true);
        Parent parent = new Parent("Khalid Benali", "parent.dash.ep@it.ma", parentUtilisateur);

        Utilisateur linaUtilisateur = creerUtilisateur("lina.dash.parent@it.ma", "Benali", "Lina",
                Role.ELEVE, true);
        Utilisateur adamUtilisateur = creerUtilisateur("adam.dash.parent@it.ma", "Benali", "Adam",
                Role.ELEVE, true);
        Utilisateur omarUtilisateur = creerUtilisateur("omar.dash.parent@it.ma", "Idrissi", "Omar",
                Role.ELEVE, true);
        Eleve lina = creerEleve("Benali", "Lina", "R940000101", linaUtilisateur);
        Eleve adam = creerEleve("Benali", "Adam", "R940000102", adamUtilisateur);
        Eleve omar = creerEleve("Idrissi", "Omar", "R940000103", omarUtilisateur);
        parent.getEleves().add(lina);
        parent.getEleves().add(adam);
        parent = parentRepository.saveAndFlush(parent);

        Inscription inscriptionLina = inscrire(lina, classeLina, annee, StatutInscription.VALIDEE);
        Inscription inscriptionAdam = inscrire(adam, classeAdam, annee, StatutInscription.VALIDEE);
        Inscription inscriptionOmar = inscrire(omar, classeLina, annee, StatutInscription.VALIDEE);

        noteRepository.save(new Note(mathLina, inscriptionLina, new BigDecimal("16")));
        noteRepository.save(new Note(physiqueLina, inscriptionLina, new BigDecimal("15")));
        noteRepository.save(new Note(mathAdam, inscriptionAdam, new BigDecimal("13")));
        noteRepository.save(new Note(mathLina, inscriptionOmar, new BigDecimal("18")));
        absenceRepository.save(new Absence(lina, LocalDate.of(2026, 12, 14), DemiJournee.MATIN,
                true, "Maladie"));
        absenceRepository.save(new Absence(lina, LocalDate.of(2026, 12, 14), DemiJournee.APRES_MIDI,
                false, null));
        absenceRepository.save(new Absence(adam, LocalDate.of(2026, 12, 14), DemiJournee.MATIN,
                false, null));

        ComptePrincipal compteParent = new ComptePrincipal(parentUtilisateur);
        BulletinDto bulletinLina = bulletinService.bulletinPour(lina.getId(), compteParent);
        BulletinDto bulletinAdam = bulletinService.bulletinPour(adam.getId(), compteParent);

        var resultat = mockMvc.perform(get("/parent").with(user(compteParent)))
                .andExpect(status().isOk())
                .andExpect(view().name("parent/tableau-de-bord"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Bonjour M. Benali")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Suivi de vos enfants · Semestre 1")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString(">KB<")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Parent")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Lina Benali")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Adam Benali")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("3AC-2")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("1AC-1")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Collège")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString(
                        bulletinLina.getMoyenneGenerale() + " / 20")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString(
                        bulletinAdam.getMoyenneGenerale() + " / 20")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString(
                        "Rang " + bulletinLina.getRang().replace(" / ", " sur "))))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("1 absence non justifiée")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Dernières notes de Lina")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("10 déc.")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Ouvrir le bulletin")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString(
                        "href=\"/parent/bulletins/" + lina.getId() + "\"")))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("Omar"))))
                .andReturn();

        TableauBordParentDto tableau = (TableauBordParentDto) resultat.getModelAndView()
                .getModel().get("tableauBord");
        assertThat(tableau.getEnfants()).extracting(EnfantDashboardDto::getPrenom)
                .containsExactly("Lina", "Adam");
        assertThat(tableau.getEnfants().get(0).getMoyenneGenerale())
                .isEqualTo(bulletinLina.getMoyenneGenerale());
        assertThat(tableau.getEnfants().get(0).getRang()).isEqualTo(bulletinLina.getRang());
        assertThat(tableau.getEnfants().get(1).getMoyenneGenerale())
                .isEqualTo(bulletinAdam.getMoyenneGenerale());
        assertThat(tableau.getEnfants().get(1).getRang()).isEqualTo(bulletinAdam.getRang());
        assertThat(tableau.getEnfants().get(0).getAbsencesNonJustifiees()).isEqualTo(1);
        assertThat(tableau.getEnfants().get(1).getAbsencesNonJustifiees()).isEqualTo(1);
        assertThat(tableau.getPrenomEnfant()).isEqualTo("Lina");
        assertThat(tableau.getUrlBulletin()).isEqualTo("/parent/bulletins/" + lina.getId());
        assertThat(tableau.getDernieresNotes()).extracting(DerniereNoteDto::getMatiere)
                .containsExactly("Mathématiques", "Physique-Chimie");

        mockMvc.perform(get("/parent/bulletins/" + lina.getId()).with(user(compteParent)))
                .andExpect(status().isOk())
                .andExpect(view().name("bulletins/bulletin"));
        mockMvc.perform(get("/parent/bulletins/" + omar.getId()).with(user(compteParent)))
                .andExpect(status().isForbidden());

        assertThat(parentRepository.compterLiensAvecEleve(parentUtilisateur.getId(), lina.getId())).isEqualTo(1);
        assertThat(parentRepository.compterLiensAvecEleve(parentUtilisateur.getId(), adam.getId())).isEqualTo(1);
        assertThat(parentRepository.compterLiensAvecEleve(parentUtilisateur.getId(), omar.getId())).isZero();
        assertThat(inscriptionAdam.getId()).isNotNull();
    }

    private <T> List<T> executerEnParallele(int nombre, Callable<T> tache) throws Exception {
        CountDownLatch prets = new CountDownLatch(nombre);
        CountDownLatch depart = new CountDownLatch(1);
        ExecutorService executeur = Executors.newFixedThreadPool(nombre);
        List<Future<T>> futures = new ArrayList<>();
        try {
            for (int i = 0; i < nombre; i++) {
                futures.add(executeur.submit(() -> {
                    prets.countDown();
                    depart.await(5, TimeUnit.SECONDS);
                    return tache.call();
                }));
            }
            assertThat(prets.await(5, TimeUnit.SECONDS)).isTrue();
            depart.countDown();
            List<T> resultats = new ArrayList<>();
            for (Future<T> future : futures) {
                resultats.add(future.get(15, TimeUnit.SECONDS));
            }
            return resultats;
        } finally {
            executeur.shutdownNow();
        }
    }
}
