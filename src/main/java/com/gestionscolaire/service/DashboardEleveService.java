package com.gestionscolaire.service;

import com.gestionscolaire.dto.BulletinDto;
import com.gestionscolaire.dto.CoursJourDto;
import com.gestionscolaire.dto.DerniereNoteDto;
import com.gestionscolaire.dto.TableauBordEleveDto;
import com.gestionscolaire.entity.AnneeScolaire;
import com.gestionscolaire.entity.Evaluation;
import com.gestionscolaire.entity.JourSemaine;
import com.gestionscolaire.entity.Role;
import com.gestionscolaire.entity.Seance;
import com.gestionscolaire.entity.StatutInscription;
import com.gestionscolaire.exception.AccesRefuseException;
import com.gestionscolaire.repository.AbsenceRepository;
import com.gestionscolaire.repository.AnneeScolaireRepository;
import com.gestionscolaire.repository.EvaluationRepository;
import com.gestionscolaire.repository.NoteRepository;
import com.gestionscolaire.repository.SeanceRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Calcule le tableau de bord de l'élève connecté à partir de ses propres
 * données. La moyenne et le rang viennent de BulletinService afin d'être
 * identiques au bulletin scolaire.
 */
@Service
@Transactional(readOnly = true)
public class DashboardEleveService {

    private static final int LIMITE_DERNIERES_NOTES = 4;
    private static final DateTimeFormatter FORMAT_DATE_MOYENNE =
            DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.FRENCH);
    private static final DateTimeFormatter FORMAT_HEURE =
            DateTimeFormatter.ofPattern("HH:mm");
    private static final Pattern DEBUT_RANG = Pattern.compile("^(\\d+)");

    private final AnneeScolaireRepository anneeScolaireRepository;
    private final BulletinService bulletinService;
    private final AbsenceRepository absenceRepository;
    private final EvaluationRepository evaluationRepository;
    private final NoteRepository noteRepository;
    private final SeanceRepository seanceRepository;
    private final LocalDate dateDemo;
    private final int semestre;
    private final String rangPrecedentTexte;

    public DashboardEleveService(AnneeScolaireRepository anneeScolaireRepository,
                                 BulletinService bulletinService,
                                 AbsenceRepository absenceRepository,
                                 EvaluationRepository evaluationRepository,
                                 NoteRepository noteRepository,
                                 SeanceRepository seanceRepository,
                                 @Value("${app.demo.date:2026-12-14}") String dateDemoTexte,
                                 @Value("${app.demo.semestre:1}") int semestre,
                                 @Value("${app.demo.rang-precedent:}") String rangPrecedentTexte) {
        this.anneeScolaireRepository = anneeScolaireRepository;
        this.bulletinService = bulletinService;
        this.absenceRepository = absenceRepository;
        this.evaluationRepository = evaluationRepository;
        this.noteRepository = noteRepository;
        this.seanceRepository = seanceRepository;
        this.dateDemo = LocalDate.parse(dateDemoTexte);
        this.semestre = semestre;
        this.rangPrecedentTexte = rangPrecedentTexte;
    }

    public TableauBordEleveDto charger(ComptePrincipal compte) {
        if (compte == null || compte.getRole() != Role.ELEVE) {
            throw new AccesRefuseException("Accès refusé.");
        }
        AnneeScolaire annee = anneeScolaireRepository.findByActiveTrue()
                .orElseThrow(() -> new IllegalStateException("Aucune année scolaire active"));
        BulletinDto bulletin = bulletinService.bulletinEleveConnecte(compte);
        Long eleveId = bulletin.getEleveId();

        Map<Long, long[]> absences = DashboardAbsences.charger(
                absenceRepository, List.of(eleveId), annee.getDateDebut(), annee.getDateFin());
        long[] compteursAbsences = absences.getOrDefault(eleveId, new long[]{0L, 0L});

        List<Evaluation> prochains = evaluationRepository.trouverProchainsPourEleve(
                annee.getId(), eleveId, semestre, dateDemo, StatutInscription.TRANSFERE,
                PageRequest.of(0, 1));
        Evaluation prochain = prochains.isEmpty() ? null : prochains.get(0);
        String prochainDevoirMatiere = prochain == null
                ? "–"
                : prochain.getEnseignement().getMatiere().getNom();
        String prochainDevoirDate = prochain == null
                ? "Aucun devoir à venir"
                : FORMAT_DATE_MOYENNE.format(prochain.getDateEvaluation());

        List<DerniereNoteDto> dernieresNotes = DashboardNotes.convertir(
                noteRepository.trouverDernieresNotesEleve(
                        eleveId, annee.getId(), semestre, StatutInscription.TRANSFERE,
                        PageRequest.of(0, LIMITE_DERNIERES_NOTES)));

        JourSemaine jour = jourSemaine(dateDemo);
        List<CoursJourDto> coursDuJour = jour == null
                ? List.of()
                : seanceRepository.trouverPourEleveEtJour(
                        annee.getId(), eleveId, jour, StatutInscription.TRANSFERE).stream()
                .map(this::versCoursJour)
                .toList();

        String[] evolution = evolutionRang(bulletin.getRang(), rangPrecedentTexte);

        return new TableauBordEleveDto(
                bulletin.getClasseNom() + " · Massar " + bulletin.getCodeMassar(),
                bulletin.getMoyenneGenerale(),
                bulletin.getSemestreLibelle(),
                bulletin.getRang(),
                evolution == null ? null : evolution[0],
                evolution == null ? null : evolution[1],
                String.valueOf(compteursAbsences[0]),
                detailAbsences(compteursAbsences[0], compteursAbsences[1]),
                prochainDevoirMatiere,
                prochainDevoirDate,
                dernieresNotes,
                coursDuJour
        );
    }

    private String detailAbsences(long total, long justifiees) {
        if (total == 0) {
            return "Aucune absence";
        }
        String detail = total > 1 ? "demi-journées" : "demi-journée";
        if (justifiees > 0) {
            detail += ", dont " + justifiees
                    + (justifiees > 1 ? " justifiées" : " justifiée");
        }
        return detail;
    }

    private String[] evolutionRang(String rangActuel, String rangPrecedentTexte) {
        Integer rangCourant = extraireRang(rangActuel);
        Integer rangPrecedent = parserEntierPositif(rangPrecedentTexte);
        if (rangCourant == null || rangPrecedent == null) {
            return null;
        }
        int ecart = rangPrecedent - rangCourant;
        if (ecart > 0) {
            return new String[]{"▲ " + ecart + (ecart > 1 ? " places" : " place"), "hausse"};
        }
        if (ecart < 0) {
            int perte = -ecart;
            return new String[]{"▼ " + perte + (perte > 1 ? " places" : " place"), "baisse"};
        }
        return new String[]{"Stable", "stable"};
    }

    private Integer extraireRang(String rang) {
        if (rang == null) {
            return null;
        }
        Matcher matcher = DEBUT_RANG.matcher(rang.trim());
        if (!matcher.find()) {
            return null;
        }
        int valeur = Integer.parseInt(matcher.group(1));
        return valeur > 0 ? valeur : null;
    }

    private Integer parserEntierPositif(String texte) {
        if (texte == null || texte.isBlank()) {
            return null;
        }
        try {
            int valeur = Integer.parseInt(texte.trim());
            return valeur > 0 ? valeur : null;
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    private CoursJourDto versCoursJour(Seance seance) {
        return new CoursJourDto(
                FORMAT_HEURE.format(seance.getHeureDebut()),
                seance.getEnseignement().getMatiere().getNom(),
                seance.getSalle()
        );
    }

    private JourSemaine jourSemaine(LocalDate date) {
        return switch (date.getDayOfWeek()) {
            case MONDAY -> JourSemaine.LUNDI;
            case TUESDAY -> JourSemaine.MARDI;
            case WEDNESDAY -> JourSemaine.MERCREDI;
            case THURSDAY -> JourSemaine.JEUDI;
            case FRIDAY -> JourSemaine.VENDREDI;
            case SATURDAY -> JourSemaine.SAMEDI;
            case SUNDAY -> null;
        };
    }
}
