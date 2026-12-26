package com.gestionscolaire.config;

import com.gestionscolaire.entity.DemiJournee;
import com.gestionscolaire.entity.JourSemaine;
import com.gestionscolaire.entity.Sexe;
import com.gestionscolaire.entity.StatutInscription;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Date;
import java.sql.Time;
import java.text.Normalizer;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * Données de démonstration reproductibles, générées uniquement en profil dev.
 * Le tirage aléatoire est déterministe (graine fixe) et les insertions sont
 * regroupées par lots. Relancer l'application ne duplique rien.
 */
@Component
@Profile("dev")
@Order(2)
public class DonneesDemoInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DonneesDemoInitializer.class);

    private static final String[] NOMS_MATIERES = {
            "Mathématiques", "Physique-Chimie", "Sciences de la vie et de la Terre",
            "Langue arabe", "Français", "Anglais", "Histoire-Géographie",
            "Éducation islamique", "Informatique"
    };
    // Index 1..9 : coefficient de la matière dans la classe.
    private static final int[] COEFFICIENTS_MATIERES = {0, 7, 5, 3, 4, 4, 2, 3, 2, 1};

    private static final String[] NIVEAUX = {"1AC", "2AC", "3AC", "TC", "1BAC", "2BAC"};
    private static final int[][] CAPACITES_CLASSES = {
            {35, 35, 35, 35, 35, 35},             // 1AC : 210
            {34, 32, 33, 31, 32, 31, 32},         // 2AC : 225
            {33, 32, 33, 33, 33, 34},             // 3AC : 198 (3AC-2 = 32)
            {35, 35, 29, 35, 35, 36},             // TC  : 205
            {31, 31, 30, 31, 30, 30, 31},         // 1BAC : 214
            {32, 33, 33, 32, 33, 33}              // 2BAC : 196
    };

    private static final String[] PRENOMS_MASCULINS = {
            "Youssef", "Mehdi", "Amine", "Anas", "Reda", "Omar", "Yassine", "Adam", "Ayoub",
            "Hamza", "Ilyas", "Rayan", "Bilal", "Aymen", "Zakaria", "Ismail", "Nabil", "Tarik",
            "Saad", "Soufiane", "Hicham", "Khalil", "Mounir", "Rachid", "Samir", "Younes", "Adil",
            "Faouzi", "Jalil", "Nizar", "Walid", "Othmane", "Idriss", "Badr", "Anouar", "Azzdine"
    };
    private static final String[] PRENOMS_FEMININS = {
            "Salma", "Hajar", "Imane", "Sara", "Nadia", "Samira", "Houda", "Meryem", "Latifa",
            "Aya", "Lina", "Sofia", "Yasmine", "Ghita", "Kenza", "Douae", "Malak", "Nour", "Rim",
            "Sanae", "Ikram", "Chaimae", "Hind", "Loubna", "Khadija", "Zineb", "Amina", "Hanane",
            "Asmae", "Wafa", "Nisrine", "Oumaima", "Kawtar", "Ilham", "Rania", "Siham"
    };
    private static final String[] NOMS = {
            "Benali", "Alaoui", "Chraibi", "Idrissi", "Tazi", "Fassi", "El Amrani", "Bennani",
            "Lahlou", "Berrada", "Skalli", "El Idrissi", "Bouzid", "Amrani", "Zerhouni", "El Fassi",
            "Bennis", "Tahiri", "Kabbaj", "Sekkat", "Belkacem", "Rahmani", "Mansouri", "El Khattabi",
            "Hakimi", "Sabri", "Naciri", "Kettani", "Bargach", "Ziani", "Moutawakil", "Mernissi",
            "Filali", "Baba", "Cheikh", "Diouri", "Glaoui", "Hariri", "Jazouli", "Kadiri", "Loudiyi",
            "Maalouf", "Naji", "Ouazzani", "Rifai"
    };
    private static final String[] PRENOMS_PARENTS = {
            "Khalid", "Samira", "Nadia", "Abdelali", "Rachid", "Houda", "Driss", "Meryem",
            "Said", "Latifa", "Mohamed", "Fatima", "Hassan", "Aicha", "Mustapha", "Karima",
            "Youssef", "Amina", "Larbi", "Souad", "Jamal", "Naima", "Aziz", "Salwa"
    };

    private static final Set<Long> CLASSES_DE_KARIM = Set.of(7L, 9L, 15L, 22L); // 2AC-1, 2AC-3, 3AC-2, TC-3
    private static final double[] MOYENNES_CIBLES_3AC2 = {
            0, 12.4, 12.9, 12.1, 12.6, 11.8, 13.0, 11.2, 14.1, 14.5
    };
    private static final double[] NOTES_LINA = {
            0, 16.0, 15.0, 14.0, 13.0, 13.5, 15.5, 9.5, 16.0, 17.0
    };
    private static final double[] NOTES_ADAM = {
            0, 14.25, 13.0, 13.5, 12.5, 12.0, 13.0, 12.0, 15.0, 14.0
    };
    private static final double[] OFFSETS_GENERIQUES = {
            0, -0.2, 0.3, -0.3, 0.1, -0.6, 0.5, -1.2, 1.5, 1.9
    };

    private static final List<EleveFixe> ELEVES_FIXES = List.of(
            new EleveFixe("Benali", "Lina", Sexe.FEMININ, LocalDate.of(2011, 5, 12), "R132056718",
                    "3AC-2", StatutInscription.VALIDEE, LocalDate.of(2026, 9, 7), 1L),
            new EleveFixe("Idrissi", "Omar", Sexe.MASCULIN, LocalDate.of(2011, 2, 18), "R134411093",
                    "3AC-2", StatutInscription.VALIDEE, LocalDate.of(2026, 9, 7), 2L),
            new EleveFixe("Tazi", "Sara", Sexe.FEMININ, LocalDate.of(2012, 4, 9), "R130982245",
                    "2AC-1", StatutInscription.VALIDEE, LocalDate.of(2026, 9, 7), 3L),
            new EleveFixe("Fassi", "Yassine", Sexe.MASCULIN, LocalDate.of(2012, 6, 21), "R136620871",
                    "2AC-1", StatutInscription.EN_ATTENTE, LocalDate.of(2026, 9, 8), 4L),
            new EleveFixe("El Amrani", "Salma", Sexe.FEMININ, LocalDate.of(2011, 9, 3), "R138204419",
                    "3AC-2", StatutInscription.VALIDEE, LocalDate.of(2026, 12, 14), 5L),
            new EleveFixe("Bennani", "Mehdi", Sexe.MASCULIN, LocalDate.of(2009, 11, 27), "R135571208",
                    "1BAC-1", StatutInscription.EN_ATTENTE, LocalDate.of(2026, 12, 14), 6L),
            new EleveFixe("Chraibi", "Hajar", Sexe.FEMININ, LocalDate.of(2012, 1, 14), "R139027764",
                    "2AC-1", StatutInscription.VALIDEE, LocalDate.of(2026, 12, 12), 7L),
            new EleveFixe("Lahlou", "Anas", Sexe.MASCULIN, LocalDate.of(2010, 8, 30), "R131448902",
                    "TC-3", StatutInscription.INCOMPLET, LocalDate.of(2026, 12, 11), 8L),
            new EleveFixe("Berrada", "Imane", Sexe.FEMININ, LocalDate.of(2010, 3, 25), "R137705536",
                    "TC-3", StatutInscription.VALIDEE, LocalDate.of(2026, 12, 10), 9L),
            new EleveFixe("Skalli", "Reda", Sexe.MASCULIN, LocalDate.of(2009, 10, 11), "R133319874",
                    "1BAC-1", StatutInscription.TRANSFERE, LocalDate.of(2026, 9, 7), 10L),
            new EleveFixe("Benali", "Adam", Sexe.MASCULIN, LocalDate.of(2013, 7, 19), null,
                    "1AC-1", StatutInscription.VALIDEE, LocalDate.of(2026, 9, 7), 1L)
    );

    private static final List<ParentFixe> PARENTS_FIXES = List.of(
            new ParentFixe(1L, "Khalid Benali", "Khalid", "Benali", "k.benali@ibnkhaldoun.ma"),
            new ParentFixe(2L, "Samira Idrissi", "Samira", "Idrissi", "samira.idrissi@example.ma"),
            new ParentFixe(3L, "Nadia Tazi", "Nadia", "Tazi", "nadia.tazi@example.ma"),
            new ParentFixe(4L, "Abdelali Fassi", "Abdelali", "Fassi", "abdelali.fassi@example.ma"),
            new ParentFixe(5L, "Rachid El Amrani", "Rachid", "El Amrani", "rachid.elamrani@example.ma"),
            new ParentFixe(6L, "Houda Bennani", "Houda", "Bennani", "houda.bennani@example.ma"),
            new ParentFixe(7L, "Driss Chraibi", "Driss", "Chraibi", "driss.chraibi@example.ma"),
            new ParentFixe(8L, "Meryem Lahlou", "Meryem", "Lahlou", "meryem.lahlou@example.ma"),
            new ParentFixe(9L, "Said Berrada", "Said", "Berrada", "said.berrada@example.ma"),
            new ParentFixe(10L, "Latifa Skalli", "Latifa", "Skalli", "latifa.skalli@example.ma")
    );

    private static final Map<Integer, String> APPRECIATIONS_LINA = Map.of(
            1, "Excellent travail.",
            2, "Très bon niveau.",
            3, "Bon travail.",
            4, "Satisfaisant.",
            5, "Participation à renforcer.",
            6, "Très bien.",
            7, "Doit réviser les leçons.",
            8, "Très bien.",
            9, "Excellent."
    );

    private final JdbcTemplate jdbcTemplate;
    private final String dateDemoTexte;
    private final String anneeScolaireLibelle;
    private final int semestre;

    public DonneesDemoInitializer(JdbcTemplate jdbcTemplate,
                                  @Value("${app.demo.date:2026-12-14}") String dateDemoTexte,
                                  @Value("${app.demo.annee-scolaire:2026-2027}") String anneeScolaireLibelle,
                                  @Value("${app.demo.semestre:1}") int semestre) {
        this.jdbcTemplate = jdbcTemplate;
        this.dateDemoTexte = dateDemoTexte;
        this.anneeScolaireLibelle = anneeScolaireLibelle;
        this.semestre = semestre;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        Long nbEleves = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM eleve", Long.class);
        if (nbEleves != null && nbEleves > 0) {
            completerChampsOptionnels();
            log.info("Données de démonstration déjà présentes : initialisation ignorée");
            return;
        }

        LocalDate dateDemo = LocalDate.parse(dateDemoTexte);
        long idAdmin = trouverIdUtilisateur("n.chraibi@ibnkhaldoun.ma");
        long idEnseignantActif = trouverIdUtilisateur("k.alaoui@ibnkhaldoun.ma");
        long idEleveActif = trouverIdUtilisateur("l.benali@ibnkhaldoun.ma");
        long idParentActif = trouverIdUtilisateur("k.benali@ibnkhaldoun.ma");
        if (idAdmin <= 0 || idEnseignantActif <= 0 || idEleveActif <= 0 || idParentActif <= 0) {
            throw new IllegalStateException("Les 4 comptes de démonstration doivent exister avant les données de démo");
        }

        Long maxUtilisateur = jdbcTemplate.queryForObject("SELECT COALESCE(MAX(id), 0) FROM utilisateur", Long.class);
        long[] prochainIdUtilisateur = {(maxUtilisateur == null ? 0 : maxUtilisateur) + 1};

        Random random = new Random(20261214L);
        List<Object[]> utilisateursInactifs = new ArrayList<>();

        List<ClasseDemo> classes = construireClasses();
        Map<String, Long> idClasseParNom = new HashMap<>();
        for (ClasseDemo classe : classes) {
            idClasseParNom.put(classe.nom(), classe.id());
        }

        // ----- Parents fixes (dont Khalid Benali, compte actif) -----
        List<ParentDemo> parents = new ArrayList<>();
        Set<String> emailsParents = new HashSet<>();
        for (ParentFixe parent : PARENTS_FIXES) {
            emailsParents.add(parent.email());
            long utilisateurId = parent.id() == 1L
                    ? idParentActif
                    : creerUtilisateurInactif(utilisateursInactifs, parent.prenom(), parent.nom(), "PARENT", prochainIdUtilisateur);
            parents.add(new ParentDemo(parent.id(), parent.nomComplet(), parent.email(), utilisateurId));
        }

        // ----- 74 enseignants, dont Karim Alaoui (compte actif) -----
        List<EnseignantDemo> enseignants = new ArrayList<>();
        enseignants.add(new EnseignantDemo(1L, "Alaoui", "Karim", idEnseignantActif));
        Set<String> nomsEnseignants = new HashSet<>();
        nomsEnseignants.add("Karim Alaoui");
        for (int id = 2; id <= 74; id++) {
            Sexe sexe = random.nextBoolean() ? Sexe.MASCULIN : Sexe.FEMININ;
            Identite identite = genererIdentite(sexe, random, nomsEnseignants);
            long utilisateurId = creerUtilisateurInactif(utilisateursInactifs, identite.nom(), identite.prenom(), "ENSEIGNANT", prochainIdUtilisateur);
            enseignants.add(new EnseignantDemo(id, identite.nom(), identite.prenom(), utilisateurId));
        }

        // ----- 1 248 élèves -----
        List<EleveDemo> eleves = new ArrayList<>();
        List<InscriptionDemo> inscriptions = new ArrayList<>();
        List<Object[]> liensParentEleve = new ArrayList<>();
        List<List<Long>> elevesParClasse = new ArrayList<>();
        for (int i = 0; i <= 38; i++) {
            elevesParClasse.add(new ArrayList<>());
        }

        Set<String> codesMassar = new HashSet<>();
        Set<String> nomsEleves = new HashSet<>();
        for (EleveFixe eleve : ELEVES_FIXES) {
            if (eleve.codeMassar() != null) {
                codesMassar.add(eleve.codeMassar());
            }
            nomsEleves.add(eleve.prenom() + " " + eleve.nom());
        }

        long prochainIdParent = 11;
        for (int index = 0; index < ELEVES_FIXES.size(); index++) {
            EleveFixe fixe = ELEVES_FIXES.get(index);
            long eleveId = index + 1L;
            long utilisateurId = eleveId == 1L
                    ? idEleveActif
                    : creerUtilisateurInactif(utilisateursInactifs, fixe.nom(), fixe.prenom(), "ELEVE", prochainIdUtilisateur);
            String codeMassar = fixe.codeMassar() != null ? fixe.codeMassar() : genererCodeMassar(random, codesMassar);
            long classeId = idClasseParNom.get(fixe.classe());

            eleves.add(new EleveDemo(eleveId, fixe.nom(), fixe.prenom(), fixe.dateNaissance(), codeMassar, fixe.sexe(), utilisateurId, classeId));
            inscriptions.add(new InscriptionDemo(eleveId, eleveId, classeId, fixe.dateInscription(), fixe.statut()));
            liensParentEleve.add(new Object[]{fixe.parentId(), eleveId});
            elevesParClasse.get((int) classeId).add(eleveId);
        }

        long prochainIdEleve = 12;
        for (ClasseDemo classe : classes) {
            List<Long> roster = elevesParClasse.get((int) classe.id());
            while (roster.size() < classe.capacite()) {
                long eleveId = prochainIdEleve++;
                Sexe sexe = random.nextBoolean() ? Sexe.MASCULIN : Sexe.FEMININ;
                Identite identite = genererIdentite(sexe, random, nomsEleves);
                String codeMassar = genererCodeMassar(random, codesMassar);
                LocalDate dateNaissance = dateNaissancePour(classe.niveau(), random);
                long utilisateurId = creerUtilisateurInactif(utilisateursInactifs, identite.nom(), identite.prenom(), "ELEVE", prochainIdUtilisateur);

                eleves.add(new EleveDemo(eleveId, identite.nom(), identite.prenom(), dateNaissance, codeMassar, sexe, utilisateurId, classe.id()));
                roster.add(eleveId);

                boolean sansParent = eleveId >= 1246;
                StatutInscription statut;
                if (sansParent) {
                    statut = StatutInscription.INCOMPLET;
                } else {
                    long parentId = prochainIdParent++;
                    String prenomParent = PRENOMS_PARENTS[random.nextInt(PRENOMS_PARENTS.length)];
                    String emailParent = genererEmailParent(prenomParent, identite.nom(), emailsParents);
                    long utilisateurParentId = creerUtilisateurInactif(utilisateursInactifs, identite.nom(), prenomParent, "PARENT", prochainIdUtilisateur);
                    parents.add(new ParentDemo(parentId, prenomParent + " " + identite.nom(), emailParent, utilisateurParentId));
                    liensParentEleve.add(new Object[]{parentId, eleveId});

                    int tirage = random.nextInt(100);
                    statut = tirage < 85 ? StatutInscription.VALIDEE
                            : (tirage < 95 ? StatutInscription.EN_ATTENTE : StatutInscription.INCOMPLET);
                }
                inscriptions.add(new InscriptionDemo(eleveId, eleveId, classe.id(), LocalDate.of(2026, 9, 7), statut));
            }
        }

        // ----- Enseignements : une matière par classe (342), professeurs répartis par matière -----
        Map<Integer, List<Long>> poolsEnseignants = construirePoolsEnseignants();
        int[] compteursPools = new int[10];
        List<EnseignementDemo> enseignements = new ArrayList<>();
        Map<String, EnseignementDemo> enseignementParCle = new HashMap<>();
        long prochainIdEnseignement = 1;
        for (ClasseDemo classe : classes) {
            for (int matiereId = 1; matiereId <= 9; matiereId++) {
                long enseignantId;
                if (matiereId == 1 && CLASSES_DE_KARIM.contains(classe.id())) {
                    enseignantId = 1L;
                } else {
                    List<Long> pool = poolsEnseignants.get(matiereId);
                    enseignantId = pool.get(compteursPools[matiereId] % pool.size());
                    compteursPools[matiereId]++;
                }
                EnseignementDemo enseignement = new EnseignementDemo(prochainIdEnseignement++, enseignantId, classe.id(), matiereId,
                        BigDecimal.valueOf(COEFFICIENTS_MATIERES[matiereId]));
                enseignements.add(enseignement);
                enseignementParCle.put(cleEnseignement(classe.id(), matiereId), enseignement);
            }
        }

        // ----- Évaluations : Devoir n°1 + dernière évaluation (Devoir n°2 ou Contrôle) -----
        List<EvaluationDemo> evaluations = new ArrayList<>();
        Map<Long, Long> devoir1ParEnseignement = new HashMap<>();
        Map<Long, Long> derniereEvaluationParEnseignement = new HashMap<>();
        long prochainIdEvaluation = 1;
        for (EnseignementDemo enseignement : enseignements) {
            LocalDate dateDevoir1 = dateDemo.minusDays(39L + (enseignement.matiereId() - 1) % 5);
            long devoir1Id = prochainIdEvaluation++;
            evaluations.add(new EvaluationDemo(devoir1Id, enseignement.id(), "Devoir n°1", semestre, dateDevoir1, BigDecimal.ONE));
            devoir1ParEnseignement.put(enseignement.id(), devoir1Id);

            String libelle = enseignement.matiereId() == 7 ? "Contrôle" : "Devoir n°2";
            LocalDate dateDerniere = dateDerniereEvaluation(enseignement, dateDemo);
            long derniereId = prochainIdEvaluation++;
            evaluations.add(new EvaluationDemo(derniereId, enseignement.id(), libelle, semestre, dateDerniere, BigDecimal.valueOf(2)));
            derniereEvaluationParEnseignement.put(enseignement.id(), derniereId);
        }
        EnseignementDemo enseignementPc3ac2 = enseignementParCle.get(cleEnseignement(15L, 2));
        evaluations.add(new EvaluationDemo(prochainIdEvaluation++, enseignementPc3ac2.id(), "Devoir n°3", semestre,
                dateDemo.plusDays(1), BigDecimal.valueOf(2)));

        // ----- Notes des élèves (0 à 20, pas de ligne si non saisie) -----
        double[][] notes = construireNotes(eleves, elevesParClasse);
        List<Object[]> notesRows = new ArrayList<>();
        long prochainIdNote = 1;
        for (EnseignementDemo enseignement : enseignements) {
            List<Long> roster = elevesParClasse.get((int) enseignement.classeId());
            long devoir1Id = devoir1ParEnseignement.get(enseignement.id());
            long derniereId = derniereEvaluationParEnseignement.get(enseignement.id());
            int matiereId = (int) enseignement.matiereId();

            for (Long eleveId : roster) {
                notesRows.add(new Object[]{
                        prochainIdNote++, devoir1Id, eleveId, decimalNote(notes[(int) (long) eleveId][matiereId])
                });
            }
            int nbNotesDerniere = nombreNotesDerniereEvaluation(enseignement, roster.size());
            for (int i = 0; i < nbNotesDerniere; i++) {
                long eleveId = roster.get(i);
                notesRows.add(new Object[]{
                        prochainIdNote++, derniereId, eleveId, decimalNote(notes[(int) eleveId][matiereId])
                });
            }
        }

        // ----- Absences : 41 demi-journées au 14/12/2026 -----
        List<Object[]> absencesRows = new ArrayList<>();
        long prochainIdAbsence = 1;
        absencesRows.add(new Object[]{prochainIdAbsence++, 1L, Date.valueOf(dateDemo), DemiJournee.MATIN.name(), true, "Maladie"});
        absencesRows.add(new Object[]{prochainIdAbsence++, 1L, Date.valueOf(dateDemo), DemiJournee.APRES_MIDI.name(), false, null});
        absencesRows.add(new Object[]{prochainIdAbsence++, 11L, Date.valueOf(dateDemo), DemiJournee.MATIN.name(), false, null});
        for (long eleveId = 12; eleveId <= 49; eleveId++) {
            DemiJournee demiJournee = eleveId % 2 == 0 ? DemiJournee.MATIN : DemiJournee.APRES_MIDI;
            boolean justifiee = eleveId % 3 == 0;
            absencesRows.add(new Object[]{
                    prochainIdAbsence++, eleveId, Date.valueOf(dateDemo), demiJournee.name(), justifiee,
                    justifiee ? "Maladie" : null
            });
        }

        // ----- Emplois du temps (2 séances par enseignement, créneaux sans conflit enseignant) -----
        List<SeanceDemo> seances = construireSeances(enseignements, enseignementParCle);

        // ----- Appréciations et décisions du conseil -----
        List<Object[]> appreciationsRows = new ArrayList<>();
        List<Object[]> decisionsRows = new ArrayList<>();
        long prochainIdAppreciation = 1;
        long prochainIdDecision = 1;
        for (EleveDemo eleve : eleves) {
            double total = 0;
            double totalCoefficients = 0;
            for (int matiereId = 1; matiereId <= 9; matiereId++) {
                double note = notes[(int) (long) eleve.id()][matiereId];
                total += note * COEFFICIENTS_MATIERES[matiereId];
                totalCoefficients += COEFFICIENTS_MATIERES[matiereId];
                String texte = eleve.id() == 1L
                        ? APPRECIATIONS_LINA.get(matiereId)
                        : appreciationPour(note);
                appreciationsRows.add(new Object[]{
                        prochainIdAppreciation++, eleve.id(), (long) matiereId, 1L, semestre, texte
                });
            }
            double moyenneGenerale = total / totalCoefficients;
            String decision = eleve.id() == 1L ? "Tableau d'honneur" : decisionPour(moyenneGenerale);
            decisionsRows.add(new Object[]{
                    prochainIdDecision++, eleve.id(), 1L, semestre, decision
            });
        }

        verifierVolumetrie(eleves, enseignants, classes, parents, liensParentEleve, inscriptions, enseignements, evaluations, notesRows, absencesRows, seances);

        // ----- Insertions par lots, dans l'ordre des clés étrangères -----
        log.info("Insertion des données de démonstration (profil dev)...");
        insererParLots("INSERT INTO utilisateur (id, email, mot_de_passe, nom, prenom, role, actif) VALUES (?, ?, ?, ?, ?, ?, ?)", utilisateursInactifs);
        insererParLots("INSERT INTO annee_scolaire (id, libelle, date_debut, date_fin, active) VALUES (?, ?, ?, ?, ?)",
                List.<Object[]>of(new Object[]{1L, anneeScolaireLibelle, Date.valueOf("2026-09-01"), Date.valueOf("2027-06-30"), true}));
        List<Object[]> matieresRows = new ArrayList<>();
        for (int i = 0; i < NOMS_MATIERES.length; i++) {
            matieresRows.add(new Object[]{(long) (i + 1), NOMS_MATIERES[i], i + 1});
        }
        insererParLots("INSERT INTO matiere (id, nom, ordre) VALUES (?, ?, ?)", matieresRows);
        List<Object[]> classesRows = new ArrayList<>();
        for (ClasseDemo classe : classes) {
            classesRows.add(new Object[]{classe.id(), classe.nom(), classe.niveau(), 1L});
        }
        insererParLots("INSERT INTO classe (id, nom, niveau, annee_scolaire_id) VALUES (?, ?, ?, ?)", classesRows);
        List<Object[]> enseignantsRows = new ArrayList<>();
        for (EnseignantDemo enseignant : enseignants) {
            enseignantsRows.add(new Object[]{enseignant.id(), enseignant.nom(), enseignant.prenom(),
                    specialitePour(enseignant.id()), enseignant.utilisateurId()});
        }
        insererParLots("INSERT INTO enseignant (id, nom, prenom, specialite, utilisateur_id) VALUES (?, ?, ?, ?, ?)", enseignantsRows);
        List<Object[]> elevesRows = new ArrayList<>();
        for (EleveDemo eleve : eleves) {
            elevesRows.add(new Object[]{
                    eleve.id(), eleve.nom(), eleve.prenom(), Date.valueOf(eleve.dateNaissance()),
                    eleve.codeMassar(), eleve.sexe().name(), adressePour(eleve.id()), eleve.utilisateurId()
            });
        }
        insererParLots("INSERT INTO eleve (id, nom, prenom, date_naissance, code_massar, sexe, adresse, utilisateur_id) VALUES (?, ?, ?, ?, ?, ?, ?, ?)", elevesRows);
        List<Object[]> parentsRows = new ArrayList<>();
        for (ParentDemo parent : parents) {
            parentsRows.add(new Object[]{parent.id(), parent.nomComplet(), parent.email(),
                    telephonePour(parent.id()), parent.utilisateurId()});
        }
        insererParLots("INSERT INTO parent (id, nom_complet, email, telephone, utilisateur_id) VALUES (?, ?, ?, ?, ?)", parentsRows);
        insererParLots("INSERT INTO parent_eleve (parent_id, eleve_id) VALUES (?, ?)", liensParentEleve);
        List<Object[]> inscriptionsRows = new ArrayList<>();
        for (InscriptionDemo inscription : inscriptions) {
            inscriptionsRows.add(new Object[]{
                    inscription.id(), inscription.eleveId(), inscription.classeId(), 1L,
                    Date.valueOf(inscription.dateInscription()), inscription.statut().name()
            });
        }
        insererParLots("INSERT INTO inscription (id, eleve_id, classe_id, annee_scolaire_id, date_inscription, statut) VALUES (?, ?, ?, ?, ?, ?)", inscriptionsRows);
        List<Object[]> enseignementsRows = new ArrayList<>();
        for (EnseignementDemo enseignement : enseignements) {
            enseignementsRows.add(new Object[]{
                    enseignement.id(), enseignement.enseignantId(), enseignement.classeId(),
                    enseignement.matiereId(), enseignement.coefficient()
            });
        }
        insererParLots("INSERT INTO enseignement (id, enseignant_id, classe_id, matiere_id, coefficient) VALUES (?, ?, ?, ?, ?)", enseignementsRows);
        List<Object[]> evaluationsRows = new ArrayList<>();
        for (EvaluationDemo evaluation : evaluations) {
            evaluationsRows.add(new Object[]{
                    evaluation.id(), evaluation.enseignementId(), evaluation.libelle(), evaluation.semestre(),
                    Date.valueOf(evaluation.dateEvaluation()), evaluation.coefficient()
            });
        }
        insererParLots("INSERT INTO evaluation (id, enseignement_id, libelle, semestre, date_evaluation, coefficient) VALUES (?, ?, ?, ?, ?, ?)", evaluationsRows);
        insererParLots("INSERT INTO note (id, evaluation_id, inscription_id, valeur) VALUES (?, ?, ?, ?)", notesRows);
        insererParLots("INSERT INTO absence (id, eleve_id, date_absence, demi_journee, justifiee, motif) VALUES (?, ?, ?, ?, ?, ?)", absencesRows);
        List<Object[]> seancesRows = new ArrayList<>();
        for (SeanceDemo seance : seances) {
            seancesRows.add(new Object[]{
                    (long) (seancesRows.size() + 1), seance.enseignementId(), seance.jour().name(),
                    Time.valueOf(seance.heureDebut()), Time.valueOf(seance.heureFin()), seance.salle()
            });
        }
        insererParLots("INSERT INTO seance (id, enseignement_id, jour, heure_debut, heure_fin, salle) VALUES (?, ?, ?, ?, ?, ?)", seancesRows);
        insererParLots("INSERT INTO appreciation (id, eleve_id, matiere_id, annee_scolaire_id, semestre, texte) VALUES (?, ?, ?, ?, ?, ?)", appreciationsRows);
        insererParLots("INSERT INTO decision_conseil (id, eleve_id, annee_scolaire_id, semestre, decision) VALUES (?, ?, ?, ?, ?)", decisionsRows);

        log.info("Données de démonstration créées : {} élèves, {} enseignants, {} classes, {} parents, {} inscriptions, {} enseignements, {} évaluations, {} notes, {} absences, {} séances, {} appréciations, {} décisions",
                eleves.size(), enseignants.size(), classes.size(), parents.size(), inscriptions.size(), enseignements.size(),
                evaluations.size(), notesRows.size(), absencesRows.size(), seances.size(), appreciationsRows.size(), decisionsRows.size());
    }

    private long trouverIdUtilisateur(String email) {
        List<Long> ids = jdbcTemplate.query("SELECT id FROM utilisateur WHERE email = ?",
                (rs, rowNum) -> rs.getLong(1), email);
        if (ids.isEmpty()) {
            throw new IllegalStateException("Compte de démonstration introuvable : " + email);
        }
        return ids.get(0);
    }

    private long creerUtilisateurInactif(List<Object[]> utilisateurs, String nom, String prenom, String role, long[] prochainId) {
        long id = prochainId[0]++;
        utilisateurs.add(new Object[]{id, null, null, nom, prenom, role, false});
        return id;
    }

    private List<ClasseDemo> construireClasses() {
        List<ClasseDemo> classes = new ArrayList<>();
        long id = 1;
        for (int n = 0; n < NIVEAUX.length; n++) {
            for (int c = 0; c < CAPACITES_CLASSES[n].length; c++) {
                classes.add(new ClasseDemo(id++, NIVEAUX[n] + "-" + (c + 1), NIVEAUX[n], CAPACITES_CLASSES[n][c]));
            }
        }
        return classes;
    }

    private Map<Integer, List<Long>> construirePoolsEnseignants() {
        int[] tailles = {0, 8, 8, 8, 9, 9, 8, 8, 8, 7}; // 73 enseignants en plus de Karim
        Map<Integer, List<Long>> pools = new HashMap<>();
        long prochainId = 2;
        for (int matiereId = 1; matiereId <= 9; matiereId++) {
            List<Long> pool = new ArrayList<>();
            for (int i = 0; i < tailles[matiereId]; i++) {
                pool.add(prochainId++);
            }
            pools.put(matiereId, pool);
        }
        return pools;
    }

    private LocalDate dateDerniereEvaluation(EnseignementDemo enseignement, LocalDate dateDemo) {
        return switch ((int) enseignement.matiereId()) {
            case 1 -> dateDemo.minusDays(4);  // Mathématiques : 10/12 pour le 14/12
            case 2 -> enseignement.classeId() == 7L ? dateDemo.minusDays(3) : dateDemo.minusDays(5); // Physique-Chimie
            case 3 -> dateDemo.minusDays(10); // SVT
            case 4 -> dateDemo.minusDays(11); // Langue arabe
            case 5 -> dateDemo.minusDays(6);  // Français
            case 6 -> dateDemo.minusDays(12); // Anglais
            case 7 -> dateDemo.minusDays(7);  // Histoire-Géographie (Contrôle)
            case 8 -> dateDemo.minusDays(13); // Éducation islamique
            case 9 -> dateDemo.minusDays(17); // Informatique
            default -> throw new IllegalStateException("Matière inconnue : " + enseignement.matiereId());
        };
    }

    private int nombreNotesDerniereEvaluation(EnseignementDemo enseignement, int effectif) {
        if (enseignement.matiereId() == 1 && enseignement.classeId() == 15L) {
            return 24; // 3AC-2 : 24 notes sur 32
        }
        if (enseignement.matiereId() == 1 && enseignement.classeId() == 9L) {
            return 13; // 2AC-3 : 13 notes sur 33
        }
        if (enseignement.matiereId() == 1 && enseignement.classeId() == 22L) {
            return 0;  // TC-3 : 0 note sur 29
        }
        if (enseignement.matiereId() == 2 && enseignement.classeId() == 7L) {
            return 22; // 2AC-1 : 12 notes manquantes sur 34
        }
        return effectif;
    }

    private double[][] construireNotes(List<EleveDemo> eleves, List<List<Long>> elevesParClasse) {
        double[][] notes = new double[1249][10];
        Random random = new Random(20261214L);

        // 3AC-2 : notes calibrées autour des moyennes de classe de la maquette 10.
        List<Long> roster3ac2 = elevesParClasse.get(15);
        List<Integer> autres3ac2 = new ArrayList<>();
        for (Long eleveId : roster3ac2) {
            if (eleveId != 1L) {
                autres3ac2.add(eleveId.intValue());
            }
        }
        double[] habiletes = new double[31];
        double[] premieres = {17.6, 16.7, 15.7};
        for (int i = 0; i < 3; i++) {
            habiletes[i] = premieres[i];
        }
        for (int i = 3; i < 31; i++) {
            habiletes[i] = Math.max(6.0, Math.min(13.6, 11.9 + 1.8 * random.nextGaussian()));
        }
        double moyenneHabiletes = 0;
        for (double h : habiletes) {
            moyenneHabiletes += h;
        }
        moyenneHabiletes /= 31.0;

        for (int matiereId = 1; matiereId <= 9; matiereId++) {
            notes[1][matiereId] = NOTES_LINA[matiereId];
            double offset = (32.0 * MOYENNES_CIBLES_3AC2[matiereId] - 31.0 * moyenneHabiletes - NOTES_LINA[matiereId]) / 31.0;
            double[] bruits = new double[31];
            double somme = 0;
            for (int i = 0; i < 31; i++) {
                bruits[i] = (random.nextDouble() * 2 - 1) * 0.45;
                somme += bruits[i];
            }
            for (int i = 0; i < 31; i++) {
                double valeur = habiletes[i] + offset + (bruits[i] - somme / 31.0);
                valeur = Math.max(0.0, Math.min(20.0, valeur));
                notes[autres3ac2.get(i)][matiereId] = arrondiQuart(valeur);
            }
        }

        // Adam Benali (1AC-1) : moyenne générale calculée 13,20.
        for (int matiereId = 1; matiereId <= 9; matiereId++) {
            notes[11][matiereId] = NOTES_ADAM[matiereId];
        }

        // Autres élèves : notes déterministes autour de 12,4.
        Set<Integer> ids3ac2 = new HashSet<>(autres3ac2);
        ids3ac2.add(1);
        for (int eleveId = 1; eleveId <= 1248; eleveId++) {
            if (ids3ac2.contains(eleveId) || eleveId == 11) {
                continue;
            }
            double habilete = Math.max(5.0, Math.min(17.5, 12.4 + 2.0 * random.nextGaussian()));
            for (int matiereId = 1; matiereId <= 9; matiereId++) {
                double bruit = (random.nextDouble() * 2 - 1) * 1.0;
                double valeur = Math.max(2.0, Math.min(19.5, habilete + OFFSETS_GENERIQUES[matiereId] + bruit));
                notes[eleveId][matiereId] = arrondiQuart(valeur);
            }
        }
        return notes;
    }

    private double arrondiQuart(double valeur) {
        return Math.round(valeur * 4.0) / 4.0;
    }

    private BigDecimal decimalNote(double valeur) {
        return BigDecimal.valueOf(valeur).setScale(2, RoundingMode.HALF_UP);
    }

    private String appreciationPour(double note) {
        if (note >= 16) {
            return "Excellent travail.";
        }
        if (note >= 15) {
            return "Très bien.";
        }
        if (note >= 14) {
            return "Très bon niveau.";
        }
        if (note >= 13) {
            return "Bon travail.";
        }
        if (note >= 12) {
            return "Satisfaisant.";
        }
        if (note >= 10) {
            return "Peut mieux faire.";
        }
        if (note >= 8) {
            return "Doit réviser les leçons.";
        }
        return "Travail insuffisant.";
    }

    private String decisionPour(double moyenne) {
        if (moyenne >= 16) {
            return "Félicitations";
        }
        if (moyenne >= 14) {
            return "Tableau d'honneur";
        }
        if (moyenne >= 12) {
            return "Encouragements";
        }
        if (moyenne >= 10) {
            return "Doit poursuivre ses efforts";
        }
        return "Avertissement travail";
    }

    private List<SeanceDemo> construireSeances(List<EnseignementDemo> enseignements,
                                               Map<String, EnseignementDemo> enseignementParCle) {
        final JourSemaine[] jours = {JourSemaine.LUNDI, JourSemaine.MARDI, JourSemaine.MERCREDI, JourSemaine.JEUDI, JourSemaine.VENDREDI};
        final LocalTime[][] creneaux = {
                {LocalTime.of(8, 30), LocalTime.of(9, 30)},
                {LocalTime.of(9, 30), LocalTime.of(10, 30)},
                {LocalTime.of(10, 30), LocalTime.of(11, 30)},
                {LocalTime.of(11, 30), LocalTime.of(12, 30)},
                {LocalTime.of(14, 30), LocalTime.of(15, 30)},
                {LocalTime.of(15, 30), LocalTime.of(16, 30)}
        };
        boolean[][] occClasse = new boolean[39][30];
        boolean[][] occEnseignant = new boolean[75][30];
        Map<Long, Integer> nbSeancesParEnseignement = new HashMap<>();
        List<SeanceDemo> seances = new ArrayList<>();

        // 3AC-2 : aucun autre cours le lundi ; Karim n'a pas cours le lundi avec 2AC-3.
        for (int slot = 0; slot < 6; slot++) {
            occClasse[15][slot] = true;
            occEnseignant[1][slot] = true;
        }

        ajouterSeanceExacte(seances, occClasse, occEnseignant, nbSeancesParEnseignement, jours, creneaux,
                enseignementParCle.get(cleEnseignement(15L, 1)), 0, 0, 1, "Salle 12"); // Math 3AC-2
        ajouterSeanceExacte(seances, occClasse, occEnseignant, nbSeancesParEnseignement, jours, creneaux,
                enseignementParCle.get(cleEnseignement(15L, 5)), 0, 1, 1, "Salle 12"); // Français 3AC-2
        ajouterSeanceExacte(seances, occClasse, occEnseignant, nbSeancesParEnseignement, jours, creneaux,
                enseignementParCle.get(cleEnseignement(15L, 6)), 0, 2, 1, "Salle 05"); // Anglais 3AC-2
        ajouterSeanceExacte(seances, occClasse, occEnseignant, nbSeancesParEnseignement, jours, creneaux,
                enseignementParCle.get(cleEnseignement(15L, 3)), 0, 4, 1, "Labo 2");  // SVT 3AC-2
        ajouterSeanceExacte(seances, occClasse, occEnseignant, nbSeancesParEnseignement, jours, creneaux,
                enseignementParCle.get(cleEnseignement(7L, 1)), 0, 2, 2, "Salle 07");  // Math 2AC-1 (10:30-12:30)
        ajouterSeanceExacte(seances, occClasse, occEnseignant, nbSeancesParEnseignement, jours, creneaux,
                enseignementParCle.get(cleEnseignement(22L, 1)), 0, 4, 1, "Salle 21"); // Math TC-3

        for (EnseignementDemo enseignement : enseignements) {
            int classeId = (int) enseignement.classeId();
            int enseignantId = (int) enseignement.enseignantId();
            while (nbSeancesParEnseignement.getOrDefault(enseignement.id(), 0) < 2) {
                boolean place = false;
                // D'abord mardi-vendredi, puis lundi en secours.
                for (int slot = 6; slot < 30 && !place; slot++) {
                    if (!occClasse[classeId][slot] && !occEnseignant[enseignantId][slot]) {
                        ajouterSeanceGenerique(seances, occClasse, occEnseignant, nbSeancesParEnseignement, jours, creneaux,
                                enseignement, classeId, enseignantId, slot);
                        place = true;
                    }
                }
                for (int slot = 0; slot < 6 && !place; slot++) {
                    if (!occClasse[classeId][slot] && !occEnseignant[enseignantId][slot]) {
                        ajouterSeanceGenerique(seances, occClasse, occEnseignant, nbSeancesParEnseignement, jours, creneaux,
                                enseignement, classeId, enseignantId, slot);
                        place = true;
                    }
                }
                if (!place) {
                    throw new IllegalStateException("Aucun créneau disponible pour l'enseignement " + enseignement.id());
                }
            }
        }
        return seances;
    }

    private void ajouterSeanceExacte(List<SeanceDemo> seances, boolean[][] occClasse, boolean[][] occEnseignant,
                                     Map<Long, Integer> nbSeances, JourSemaine[] jours, LocalTime[][] creneaux,
                                     EnseignementDemo enseignement, int jourIndex, int creneauIndex, int nbCreneaux, String salle) {
        int classeId = (int) enseignement.classeId();
        int enseignantId = (int) enseignement.enseignantId();
        int slot = jourIndex * 6 + creneauIndex;
        seances.add(new SeanceDemo(enseignement.id(), jours[jourIndex],
                creneaux[creneauIndex][0], creneaux[creneauIndex + nbCreneaux - 1][1], salle));
        for (int i = 0; i < nbCreneaux; i++) {
            occClasse[classeId][slot + i] = true;
            occEnseignant[enseignantId][slot + i] = true;
        }
        nbSeances.merge(enseignement.id(), 1, Integer::sum);
    }

    private void ajouterSeanceGenerique(List<SeanceDemo> seances, boolean[][] occClasse, boolean[][] occEnseignant,
                                        Map<Long, Integer> nbSeances, JourSemaine[] jours, LocalTime[][] creneaux,
                                        EnseignementDemo enseignement, int classeId, int enseignantId, int slot) {
        occClasse[classeId][slot] = true;
        occEnseignant[enseignantId][slot] = true;
        int jourIndex = slot / 6;
        int creneauIndex = slot % 6;
        seances.add(new SeanceDemo(enseignement.id(), jours[jourIndex],
                creneaux[creneauIndex][0], creneaux[creneauIndex][1], "Salle " + (100 + classeId)));
        nbSeances.merge(enseignement.id(), 1, Integer::sum);
    }

    private String cleEnseignement(long classeId, int matiereId) {
        return classeId + "-" + matiereId;
    }

    private String adressePour(long eleveId) {
        String[] rues = {"Ibn Sina", "Al Massira", "Mohammed V", "Hassan II", "Ibn Battouta", "Al Andalous"};
        return "N° " + ((eleveId % 97) + 1) + ", rue " + rues[(int) (eleveId % 6)] + ", Rabat";
    }

    private String telephonePour(long parentId) {
        return String.format("06%08d", 11_999_999 + parentId);
    }

    private String specialitePour(long enseignantId) {
        if (enseignantId <= 9) {
            return NOMS_MATIERES[0];
        }
        if (enseignantId <= 17) {
            return NOMS_MATIERES[1];
        }
        if (enseignantId <= 25) {
            return NOMS_MATIERES[2];
        }
        if (enseignantId <= 34) {
            return NOMS_MATIERES[3];
        }
        if (enseignantId <= 43) {
            return NOMS_MATIERES[4];
        }
        if (enseignantId <= 51) {
            return NOMS_MATIERES[5];
        }
        if (enseignantId <= 59) {
            return NOMS_MATIERES[6];
        }
        if (enseignantId <= 67) {
            return NOMS_MATIERES[7];
        }
        return NOMS_MATIERES[8];
    }

    /**
     * Complète les colonnes facultatives ajoutées par la migration V3 sur une base
     * de démonstration créée avant cette migration, sans dupliquer aucune ligne.
     */
    private void completerChampsOptionnels() {
        jdbcTemplate.update("""
                UPDATE eleve
                SET adresse = CONCAT('N° ', (id % 97) + 1, ', rue ',
                    ELT((id % 6) + 1, 'Ibn Sina', 'Al Massira', 'Mohammed V', 'Hassan II', 'Ibn Battouta', 'Al Andalous'),
                    ', Rabat')
                WHERE adresse IS NULL
                """);
        jdbcTemplate.update("""
                UPDATE parent
                SET telephone = CONCAT('06', LPAD(11999999 + id, 8, '0'))
                WHERE telephone IS NULL
                """);
        jdbcTemplate.update("""
                UPDATE enseignant ens
                JOIN (
                    SELECT enseignant_id, MIN(matiere_id) AS matiere_id
                    FROM enseignement
                    GROUP BY enseignant_id
                ) premier ON premier.enseignant_id = ens.id
                JOIN matiere m ON m.id = premier.matiere_id
                SET ens.specialite = m.nom
                WHERE ens.specialite IS NULL
                """);
    }

    private String genererCodeMassar(Random random, Set<String> codes) {
        String code;
        do {
            code = String.format("R%09d", 100_000_000 + random.nextInt(900_000_000));
        } while (!codes.add(code));
        return code;
    }

    private Identite genererIdentite(Sexe sexe, Random random, Set<String> nomsUtilises) {
        String[] prenoms = sexe == Sexe.FEMININ ? PRENOMS_FEMININS : PRENOMS_MASCULINS;
        for (int essai = 0; essai < 2000; essai++) {
            String prenom = prenoms[random.nextInt(prenoms.length)];
            String nom = NOMS[random.nextInt(NOMS.length)];
            if (nomsUtilises.add(prenom + " " + nom)) {
                return new Identite(nom, prenom);
            }
        }
        throw new IllegalStateException("Impossible de générer un nom unique");
    }

    private LocalDate dateNaissancePour(String niveau, Random random) {
        int annee = switch (niveau) {
            case "1AC" -> 2013;
            case "2AC" -> 2012;
            case "3AC" -> 2011;
            case "TC" -> 2010;
            case "1BAC" -> 2009;
            case "2BAC" -> 2008;
            default -> throw new IllegalStateException("Niveau inconnu : " + niveau);
        };
        return LocalDate.of(annee, 1 + random.nextInt(12), 1 + random.nextInt(28));
    }

    private String genererEmailParent(String prenom, String nom, Set<String> emails) {
        String base = Normalizer.normalize(prenom + "." + nom, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z.]", "");
        String email = base + "@example.ma";
        int suffixe = 2;
        while (!emails.add(email)) {
            email = base + suffixe++ + "@example.ma";
        }
        return email;
    }

    private void insererParLots(String sql, List<Object[]> lignes) {
        for (int debut = 0; debut < lignes.size(); debut += 500) {
            int fin = Math.min(debut + 500, lignes.size());
            jdbcTemplate.batchUpdate(sql, lignes.subList(debut, fin));
        }
    }

    private void verifierVolumetrie(List<EleveDemo> eleves, List<EnseignantDemo> enseignants, List<ClasseDemo> classes,
                                    List<ParentDemo> parents, List<Object[]> liensParentEleve, List<InscriptionDemo> inscriptions,
                                    List<EnseignementDemo> enseignements, List<EvaluationDemo> evaluations,
                                    List<Object[]> notes, List<Object[]> absences, List<SeanceDemo> seances) {
        if (eleves.size() != 1248 || enseignants.size() != 74 || classes.size() != 38 || parents.size() != 1244
                || liensParentEleve.size() != 1245 || inscriptions.size() != 1248 || enseignements.size() != 342
                || evaluations.size() != 685 || notes.size() != 22395 || absences.size() != 41 || seances.size() != 684) {
            throw new IllegalStateException("Volumétrie de démonstration inattendue : élèves=" + eleves.size()
                    + ", enseignants=" + enseignants.size() + ", classes=" + classes.size()
                    + ", parents=" + parents.size() + ", liens=" + liensParentEleve.size()
                    + ", inscriptions=" + inscriptions.size() + ", enseignements=" + enseignements.size()
                    + ", évaluations=" + evaluations.size() + ", notes=" + notes.size()
                    + ", absences=" + absences.size() + ", séances=" + seances.size());
        }
    }

    private record ClasseDemo(long id, String nom, String niveau, int capacite) {
    }

    private record EnseignantDemo(long id, String nom, String prenom, long utilisateurId) {
    }

    private record EleveDemo(long id, String nom, String prenom, LocalDate dateNaissance, String codeMassar,
                             Sexe sexe, long utilisateurId, long classeId) {
    }

    private record ParentDemo(long id, String nomComplet, String email, long utilisateurId) {
    }

    private record InscriptionDemo(long id, long eleveId, long classeId, LocalDate dateInscription,
                                   StatutInscription statut) {
    }

    private record EnseignementDemo(long id, long enseignantId, long classeId, long matiereId, BigDecimal coefficient) {
    }

    private record EvaluationDemo(long id, long enseignementId, String libelle, int semestre,
                                  LocalDate dateEvaluation, BigDecimal coefficient) {
    }

    private record SeanceDemo(long enseignementId, JourSemaine jour, LocalTime heureDebut, LocalTime heureFin, String salle) {
    }

    private record EleveFixe(String nom, String prenom, Sexe sexe, LocalDate dateNaissance, String codeMassar,
                             String classe, StatutInscription statut, LocalDate dateInscription, long parentId) {
    }

    private record ParentFixe(long id, String nomComplet, String prenom, String nom, String email) {
    }

    private record Identite(String nom, String prenom) {
    }
}
