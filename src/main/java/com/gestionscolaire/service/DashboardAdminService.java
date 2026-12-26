package com.gestionscolaire.service;

import com.gestionscolaire.dto.AlerteDashboardDto;
import com.gestionscolaire.dto.EffectifNiveauDto;
import com.gestionscolaire.dto.InscriptionRecenteDto;
import com.gestionscolaire.dto.TableauBordAdminDto;
import com.gestionscolaire.entity.AnneeScolaire;
import com.gestionscolaire.entity.Inscription;
import com.gestionscolaire.entity.StatutInscription;
import com.gestionscolaire.repository.AbsenceRepository;
import com.gestionscolaire.repository.AnneeScolaireRepository;
import com.gestionscolaire.repository.ClasseRepository;
import com.gestionscolaire.repository.EnseignantRepository;
import com.gestionscolaire.repository.EvaluationRepository;
import com.gestionscolaire.repository.InscriptionRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Calcule le tableau de bord administrateur à partir de la base.
 * Toutes les données sont chargées par requêtes agrégées, sans requête par
 * niveau, par alerte ou par inscription récente.
 */
@Service
@Transactional(readOnly = true)
public class DashboardAdminService {

    private static final List<String> NIVEAUX_ORDONNES = List.of("1AC", "2AC", "3AC", "TC", "1BAC", "2BAC");
    private static final Pattern LIBELLE_ANNE = Pattern.compile("^(\\d{4})-\\d{4}$");
    private static final DateTimeFormatter FORMAT_CLOTURE =
            DateTimeFormatter.ofPattern("d MMMM", Locale.FRENCH);

    private final AnneeScolaireRepository anneeScolaireRepository;
    private final InscriptionRepository inscriptionRepository;
    private final EnseignantRepository enseignantRepository;
    private final ClasseRepository classeRepository;
    private final AbsenceRepository absenceRepository;
    private final EvaluationRepository evaluationRepository;
    private final LocalDate dateDemo;
    private final int semestre;
    private final Long effectifAnneePrecedente;
    private final LocalDate dateClotureSaisie;

    public DashboardAdminService(AnneeScolaireRepository anneeScolaireRepository,
                                 InscriptionRepository inscriptionRepository,
                                 EnseignantRepository enseignantRepository,
                                 ClasseRepository classeRepository,
                                 AbsenceRepository absenceRepository,
                                 EvaluationRepository evaluationRepository,
                                 @Value("${app.demo.date:2026-12-14}") String dateDemoTexte,
                                 @Value("${app.demo.semestre:1}") int semestre,
                                 @Value("${app.demo.effectif-2025-2026:}") String effectifAnneePrecedenteTexte,
                                 @Value("${app.demo.cloture-saisie-notes:}") String dateClotureSaisieTexte) {
        this.anneeScolaireRepository = anneeScolaireRepository;
        this.inscriptionRepository = inscriptionRepository;
        this.enseignantRepository = enseignantRepository;
        this.classeRepository = classeRepository;
        this.absenceRepository = absenceRepository;
        this.evaluationRepository = evaluationRepository;
        this.dateDemo = LocalDate.parse(dateDemoTexte);
        this.semestre = semestre;
        this.effectifAnneePrecedente = parserEffectif(effectifAnneePrecedenteTexte);
        this.dateClotureSaisie = parserDate(dateClotureSaisieTexte);
    }

    public TableauBordAdminDto charger() {
        AnneeScolaire annee = anneeScolaireRepository.findByActiveTrue()
                .orElseThrow(() -> new IllegalStateException("Aucune année scolaire active"));

        long enseignants = enseignantRepository.count();
        List<Object[]> lignesNiveaux = classeRepository.compterClassesEtEffectifsParNiveau(annee.getId());

        Map<String, long[]> donneesParNiveau = new LinkedHashMap<>();
        for (Object[] ligne : lignesNiveaux) {
            if (ligne == null || ligne.length < 3 || !(ligne[0] instanceof String niveau)) {
                continue;
            }
            long[] valeurs = donneesParNiveau.computeIfAbsent(niveau, cle -> new long[2]);
            valeurs[0] += nombre(ligne[1]);
            valeurs[1] += nombre(ligne[2]);
        }

        List<String> niveaux = new ArrayList<>(donneesParNiveau.keySet());
        niveaux.sort(Comparator.comparingInt(this::ordreNiveau).thenComparing(Comparator.naturalOrder()));

        long totalClasses = 0;
        long totalInscrits = 0;
        long effectifMaximal = 0;
        for (String niveau : niveaux) {
            long[] valeurs = donneesParNiveau.get(niveau);
            totalClasses += valeurs[0];
            totalInscrits += valeurs[1];
            effectifMaximal = Math.max(effectifMaximal, valeurs[1]);
        }

        List<EffectifNiveauDto> effectifsNiveaux = new ArrayList<>();
        for (String niveau : niveaux) {
            long effectif = donneesParNiveau.get(niveau)[1];
            int hauteur = effectifMaximal == 0
                    ? 0
                    : (int) Math.round(effectif * 100.0 / effectifMaximal);
            effectifsNiveaux.add(new EffectifNiveauDto(
                    niveau,
                    effectif,
                    formaterNombre(effectif),
                    hauteur,
                    "3AC".equals(niveau)
            ));
        }

        long absences = absenceRepository.countByDateAbsence(dateDemo);
        String pourcentageAbsences = totalInscrits == 0
                ? "0,0 % des élèves"
                : BigDecimal.valueOf(absences)
                        .multiply(BigDecimal.valueOf(100))
                        .divide(BigDecimal.valueOf(totalInscrits), 1, RoundingMode.HALF_UP)
                        .toPlainString().replace('.', ',') + " % des élèves";

        String comparaison = null;
        String tendance = null;
        if (effectifAnneePrecedente != null) {
            long ecart = totalInscrits - effectifAnneePrecedente;
            String anneePrecedente = libelleAnneePrecedente(annee.getLibelle());
            if (ecart > 0) {
                tendance = "hausse";
                comparaison = "+" + ecart + " par rapport à " + anneePrecedente;
            } else if (ecart < 0) {
                tendance = "baisse";
                comparaison = ecart + " par rapport à " + anneePrecedente;
            } else {
                tendance = "stable";
                comparaison = "Stable par rapport à " + anneePrecedente;
            }
        }

        List<AlerteDashboardDto> alertes = construireAlertes(annee);

        List<InscriptionRecenteDto> dernieresInscriptions = inscriptionRepository
                .rechercherRecentes(PageRequest.of(0, 4)).stream()
                .map(this::versInscriptionRecente)
                .toList();

        long nombreNiveaux = effectifsNiveaux.size();
        String sousTitreClasses = nombreNiveaux + (nombreNiveaux > 1 ? " niveaux" : " niveau");
        String sousTitreEnseignants = enseignants == 0 ? "Aucun enseignant" : "Stable";

        return new TableauBordAdminDto(
                "Vue d'ensemble de l'établissement · Semestre " + semestre + " " + annee.getLibelle(),
                annee.getLibelle(),
                totalInscrits,
                formaterNombre(totalInscrits),
                comparaison,
                tendance,
                enseignants,
                formaterNombre(enseignants),
                sousTitreEnseignants,
                totalClasses,
                formaterNombre(totalClasses),
                sousTitreClasses,
                absences,
                formaterNombre(absences),
                pourcentageAbsences,
                List.copyOf(effectifsNiveaux),
                List.copyOf(alertes),
                dernieresInscriptions
        );
    }

    private List<AlerteDashboardDto> construireAlertes(AnneeScolaire annee) {
        List<AlerteDashboardDto> alertes = new ArrayList<>();

        List<Object[]> evaluationsIncompletes = evaluationRepository.trouverEvaluationsAvecNotesManquantes(
                annee.getId(), semestre, dateDemo, StatutInscription.TRANSFERE);
        if (!evaluationsIncompletes.isEmpty()) {
            Object[] ligne = evaluationsIncompletes.get(0);
            long manquantes = nombre(ligne[5]);
            String classe = String.valueOf(ligne[3]);
            String matiere = String.valueOf(ligne[4]);
            String texte = manquantes + (manquantes > 1 ? " notes manquantes en " : " note manquante en ")
                    + matiere + ", " + classe;
            alertes.add(new AlerteDashboardDto("attention", "À traiter", texte));
        }

        long sansParent = inscriptionRepository.compterInscriptionsSansParent(annee.getId());
        if (sansParent > 0) {
            alertes.add(new AlerteDashboardDto("danger", "Urgent",
                    sansParent + (sansParent > 1 ? " dossiers sans parent associé" : " dossier sans parent associé")));
        }

        if (dateClotureSaisie != null && !dateClotureSaisie.isBefore(dateDemo)) {
            alertes.add(new AlerteDashboardDto("neutre", "Info",
                    "Clôture de la saisie des notes le " + FORMAT_CLOTURE.format(dateClotureSaisie)));
        }
        return alertes;
    }

    private InscriptionRecenteDto versInscriptionRecente(Inscription inscription) {
        return new InscriptionRecenteDto(
                inscription.getEleve().getId(),
                inscription.getEleve().getNom(),
                inscription.getEleve().getPrenom(),
                inscription.getEleve().getCodeMassar(),
                inscription.getClasse().getNom(),
                inscription.getAnneeScolaire().getLibelle(),
                inscription.getDateInscription(),
                inscription.getStatut()
        );
    }

    private int ordreNiveau(String niveau) {
        int index = NIVEAUX_ORDONNES.indexOf(niveau);
        return index < 0 ? Integer.MAX_VALUE : index;
    }

    private String libelleAnneePrecedente(String libelle) {
        if (libelle == null) {
            return "l'année précédente";
        }
        Matcher matcher = LIBELLE_ANNE.matcher(libelle.trim());
        if (!matcher.matches()) {
            return "l'année précédente";
        }
        int debut = Integer.parseInt(matcher.group(1));
        return (debut - 1) + "-" + debut;
    }

    private Long parserEffectif(String texte) {
        if (texte == null || texte.isBlank()) {
            return null;
        }
        try {
            long valeur = Long.parseLong(texte.trim());
            return valeur >= 0 ? valeur : null;
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    private LocalDate parserDate(String texte) {
        if (texte == null || texte.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(texte.trim());
        } catch (DateTimeParseException exception) {
            return null;
        }
    }

    private long nombre(Object valeur) {
        if (valeur instanceof Number nombre) {
            return nombre.longValue();
        }
        return Long.parseLong(String.valueOf(valeur));
    }

    private String formaterNombre(long valeur) {
        return String.valueOf(valeur).replaceAll("(\\d)(?=(\\d{3})+$)", "$1 ");
    }
}
