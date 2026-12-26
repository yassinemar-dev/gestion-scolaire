package com.gestionscolaire.service;

import com.gestionscolaire.dto.BulletinDto;
import com.gestionscolaire.dto.ElementPaginationDto;
import com.gestionscolaire.dto.LigneBulletinDto;
import com.gestionscolaire.dto.ListeBulletinsDto;
import com.gestionscolaire.dto.SelectionBulletinDto;
import com.gestionscolaire.entity.AnneeScolaire;
import com.gestionscolaire.entity.Appreciation;
import com.gestionscolaire.entity.Classe;
import com.gestionscolaire.entity.DecisionConseil;
import com.gestionscolaire.entity.Eleve;
import com.gestionscolaire.entity.Enseignement;
import com.gestionscolaire.entity.Evaluation;
import com.gestionscolaire.entity.Inscription;
import com.gestionscolaire.entity.Note;
import com.gestionscolaire.entity.Parent;
import com.gestionscolaire.entity.Role;
import com.gestionscolaire.entity.StatutInscription;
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
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Calcule le bulletin d'un élève à partir de la classe et du semestre actifs.
 * Toutes les données de la classe sont chargées par requêtes groupées, jamais
 * par élève ou par matière.
 */
@Service
@Transactional(readOnly = true)
public class BulletinService {

    private static final int TAILLE_PAGE = 10;

    private final AnneeScolaireRepository anneeScolaireRepository;
    private final InscriptionRepository inscriptionRepository;
    private final EleveRepository eleveRepository;
    private final ParentRepository parentRepository;
    private final EnseignementRepository enseignementRepository;
    private final EvaluationRepository evaluationRepository;
    private final NoteRepository noteRepository;
    private final AbsenceRepository absenceRepository;
    private final AppreciationRepository appreciationRepository;
    private final DecisionConseilRepository decisionConseilRepository;
    private final int semestre;

    public BulletinService(AnneeScolaireRepository anneeScolaireRepository,
                           InscriptionRepository inscriptionRepository,
                           EleveRepository eleveRepository,
                           ParentRepository parentRepository,
                           EnseignementRepository enseignementRepository,
                           EvaluationRepository evaluationRepository,
                           NoteRepository noteRepository,
                           AbsenceRepository absenceRepository,
                           AppreciationRepository appreciationRepository,
                           DecisionConseilRepository decisionConseilRepository,
                           @Value("${app.demo.semestre:1}") int semestre) {
        this.anneeScolaireRepository = anneeScolaireRepository;
        this.inscriptionRepository = inscriptionRepository;
        this.eleveRepository = eleveRepository;
        this.parentRepository = parentRepository;
        this.enseignementRepository = enseignementRepository;
        this.evaluationRepository = evaluationRepository;
        this.noteRepository = noteRepository;
        this.absenceRepository = absenceRepository;
        this.appreciationRepository = appreciationRepository;
        this.decisionConseilRepository = decisionConseilRepository;
        this.semestre = semestre;
    }

    public BulletinDto bulletinPour(Long eleveId, ComptePrincipal compte) {
        if (eleveId == null) {
            throw new AccesRefuseException("Élève non précisé.");
        }
        verifierAcces(eleveId, compte);
        return construireBulletin(eleveId);
    }

    public BulletinDto bulletinEleveConnecte(ComptePrincipal compte) {
        if (compte == null || compte.getRole() != Role.ELEVE) {
            throw new AccesRefuseException("Accès refusé.");
        }
        Long eleveId = eleveRepository.findByUtilisateurId(compte.getId())
                .map(Eleve::getId)
                .orElseThrow(() -> new AccesRefuseException("Profil élève introuvable."));
        return construireBulletin(eleveId);
    }

    public List<SelectionBulletinDto> enfantsDuParent(ComptePrincipal compte) {
        if (compte == null || compte.getRole() != Role.PARENT) {
            throw new AccesRefuseException("Accès refusé.");
        }
        Parent parent = parentRepository.findByUtilisateurId(compte.getId())
                .orElseThrow(() -> new AccesRefuseException("Profil parent introuvable."));
        AnneeScolaire annee = anneeActive();
        return inscriptionRepository.trouverEnfantsPourBulletins(parent.getId(), annee.getId()).stream()
                .map(this::versSelection)
                .toList();
    }

    public ListeBulletinsDto listerPourAdmin(String q, int pageDemandee) {
        AnneeScolaire annee = anneeActive();
        String recherche = normaliserRecherche(q);
        int page = Math.max(pageDemandee, 0);

        Page<Inscription> resultat = inscriptionRepository.rechercherEleves(
                annee.getId(), recherche, null, null, PageRequest.of(page, TAILLE_PAGE));
        if (resultat.getTotalPages() > 0 && page >= resultat.getTotalPages()) {
            page = resultat.getTotalPages() - 1;
            resultat = inscriptionRepository.rechercherEleves(
                    annee.getId(), recherche, null, null, PageRequest.of(page, TAILLE_PAGE));
        }

        List<SelectionBulletinDto> eleves = resultat.getContent().stream()
                .map(this::versSelection)
                .toList();

        return new ListeBulletinsDto(
                eleves,
                construirePagination(page, resultat.getTotalPages()),
                recherche,
                page,
                resultat.getTotalPages(),
                resultat.getTotalElements()
        );
    }

    private void verifierAcces(Long eleveId, ComptePrincipal compte) {
        if (compte == null) {
            throw new AccesRefuseException("Accès refusé.");
        }
        switch (compte.getRole()) {
            case ADMIN -> {
                // L'administrateur peut consulter tous les bulletins.
            }
            case ELEVE -> {
                Long propreId = eleveRepository.findByUtilisateurId(compte.getId())
                        .map(Eleve::getId)
                        .orElseThrow(() -> new AccesRefuseException("Profil élève introuvable."));
                if (!propreId.equals(eleveId)) {
                    throw new AccesRefuseException("Vous ne pouvez consulter que votre bulletin.");
                }
            }
            case PARENT -> {
                if (parentRepository.compterLiensAvecEleve(compte.getId(), eleveId) == 0) {
                    throw new AccesRefuseException("Cet élève n'est pas rattaché à votre compte parent.");
                }
            }
            default -> throw new AccesRefuseException("Accès refusé.");
        }
    }

    private BulletinDto construireBulletin(Long eleveId) {
        AnneeScolaire annee = anneeActive();
        Inscription inscription = inscriptionRepository.trouverPourBulletin(eleveId, annee.getId())
                .orElseThrow(() -> new AccesRefuseException("Aucune inscription active pour cet élève."));

        Eleve eleve = inscription.getEleve();
        Classe classe = inscription.getClasse();

        List<Inscription> roster = inscriptionRepository.trouverPourSaisieNotes(classe.getId(), annee.getId()).stream()
                .filter(i -> i.getStatut() != StatutInscription.TRANSFERE)
                .toList();
        int effectif = roster.size();

        List<Enseignement> enseignements = enseignementRepository.trouverParClassePourBulletin(classe.getId());
        Map<Long, Enseignement> enseignementParId = new HashMap<>();
        for (Enseignement enseignement : enseignements) {
            enseignementParId.put(enseignement.getId(), enseignement);
        }

        List<Evaluation> evaluations = evaluationRepository.trouverParClasseEtSemestre(classe.getId(), semestre);
        Map<Long, BigDecimal> coefficientEvaluation = new HashMap<>();
        Map<Long, Long> matiereParEvaluation = new HashMap<>();
        for (Evaluation evaluation : evaluations) {
            coefficientEvaluation.put(evaluation.getId(), evaluation.getCoefficient());
            Enseignement enseignement = enseignementParId.get(evaluation.getEnseignement().getId());
            if (enseignement != null) {
                matiereParEvaluation.put(evaluation.getId(), enseignement.getMatiere().getId());
            }
        }

        Map<Long, Map<Long, Cumul>> cumulsParInscription = new HashMap<>();
        for (Note note : noteRepository.trouverPourBulletinClasse(
                classe.getId(), annee.getId(), semestre, StatutInscription.TRANSFERE)) {
            Long evaluationId = note.getEvaluation().getId();
            Long matiereId = matiereParEvaluation.get(evaluationId);
            BigDecimal coefficient = coefficientEvaluation.get(evaluationId);
            if (matiereId == null || coefficient == null) {
                continue;
            }
            cumulsParInscription
                    .computeIfAbsent(note.getInscription().getId(), cle -> new HashMap<>())
                    .computeIfAbsent(matiereId, cle -> new Cumul())
                    .ajouter(note.getValeur(), coefficient);
        }

        Map<Long, MoyennesEleve> moyennesRoster = new HashMap<>();
        for (Inscription membre : roster) {
            moyennesRoster.put(membre.getId(), calculerMoyennes(membre.getId(), enseignements, cumulsParInscription));
        }
        MoyennesEleve moyennesCible = calculerMoyennes(inscription.getId(), enseignements, cumulsParInscription);

        Map<Long, StatsMatiere> statsParMatiere = calculerStatsParMatiere(enseignements, roster, moyennesRoster);
        BigDecimal moyenneClasseGenerale = calculerMoyenneClasseGenerale(roster, moyennesRoster);

        Map<Long, String> appreciations = new HashMap<>();
        for (Appreciation appreciation : appreciationRepository.trouverPourBulletin(eleveId, annee.getId(), semestre)) {
            appreciations.put(appreciation.getMatiere().getId(), appreciation.getTexte());
        }

        List<LigneBulletinDto> lignes = new ArrayList<>();
        for (Enseignement enseignement : enseignements) {
            Long matiereId = enseignement.getMatiere().getId();
            BigDecimal moyenneMatiere = moyennesCible.parMatiere().get(matiereId);
            StatsMatiere stats = statsParMatiere.get(matiereId);
            lignes.add(new LigneBulletinDto(
                    matiereId,
                    enseignement.getMatiere().getNom(),
                    formatNote(enseignement.getCoefficient()),
                    moyenneMatiere == null ? "–" : formatNote(moyenneMatiere),
                    stats.moyenne() == null ? "–" : formatMoyenneClasse(stats.moyenne()),
                    stats.minimum() == null ? null : formatNote(stats.minimum()),
                    stats.maximum() == null ? null : formatNote(stats.maximum()),
                    appreciations.getOrDefault(matiereId, "–"),
                    moyenneMatiere == null
            ));
        }

        boolean provisoire = lignes.stream().anyMatch(LigneBulletinDto::isProvisoire);
        BigDecimal moyenneGenerale = moyennesCible.generale();

        long absences = absenceRepository.countByEleveIdAndDateAbsenceBetween(
                eleveId, annee.getDateDebut(), annee.getDateFin());
        String texteAbsences = absences + (absences > 1 ? " demi-journées" : " demi-journée");

        String decision = decisionConseilRepository
                .findByEleveIdAndAnneeScolaireIdAndSemestre(eleveId, annee.getId(), semestre)
                .map(DecisionConseil::getDecision)
                .orElse(null);

        return new BulletinDto(
                eleve.getId(),
                eleve.getNom(),
                eleve.getPrenom(),
                eleve.getCodeMassar(),
                classe.getNom(),
                effectif,
                annee.getLibelle(),
                semestre,
                List.copyOf(lignes),
                moyenneGenerale == null ? "–" : formatMoyenneGenerale(moyenneGenerale),
                moyenneClasseGenerale == null ? "–" : formatMoyenneGenerale(moyenneClasseGenerale),
                calculerRang(moyenneGenerale, effectif, roster, moyennesRoster),
                texteAbsences,
                decision,
                typeBadgeDecision(decision),
                provisoire,
                nomFichierPdf(eleve, classe.getNom(), annee.getLibelle())
        );
    }

    private MoyennesEleve calculerMoyennes(Long inscriptionId, List<Enseignement> enseignements,
                                           Map<Long, Map<Long, Cumul>> cumulsParInscription) {
        Map<Long, Cumul> cumuls = cumulsParInscription.getOrDefault(inscriptionId, Map.of());
        Map<Long, BigDecimal> parMatiere = new LinkedHashMap<>();
        BigDecimal total = BigDecimal.ZERO;
        BigDecimal totalCoefficients = BigDecimal.ZERO;

        for (Enseignement enseignement : enseignements) {
            Long matiereId = enseignement.getMatiere().getId();
            Cumul cumul = cumuls.get(matiereId);
            BigDecimal moyenne = cumul == null || cumul.coefficientTotal().signum() == 0
                    ? null
                    : cumul.somme().divide(cumul.coefficientTotal(), 2, RoundingMode.HALF_UP);
            parMatiere.put(matiereId, moyenne);
            if (moyenne != null) {
                total = total.add(moyenne.multiply(enseignement.getCoefficient()));
                totalCoefficients = totalCoefficients.add(enseignement.getCoefficient());
            }
        }

        BigDecimal generale = totalCoefficients.signum() == 0
                ? null
                : total.divide(totalCoefficients, 2, RoundingMode.HALF_UP);
        return new MoyennesEleve(parMatiere, generale);
    }

    private Map<Long, StatsMatiere> calculerStatsParMatiere(List<Enseignement> enseignements,
                                                             List<Inscription> roster,
                                                             Map<Long, MoyennesEleve> moyennesRoster) {
        Map<Long, StatsMatiere> stats = new HashMap<>();
        for (Enseignement enseignement : enseignements) {
            Long matiereId = enseignement.getMatiere().getId();
            List<BigDecimal> valeurs = new ArrayList<>();
            for (Inscription membre : roster) {
                BigDecimal moyenne = moyennesRoster.get(membre.getId()).parMatiere().get(matiereId);
                if (moyenne != null) {
                    valeurs.add(moyenne);
                }
            }
            if (valeurs.isEmpty()) {
                stats.put(matiereId, new StatsMatiere(null, null, null));
                continue;
            }
            BigDecimal somme = BigDecimal.ZERO;
            for (BigDecimal valeur : valeurs) {
                somme = somme.add(valeur);
            }
            BigDecimal moyenne = somme.divide(BigDecimal.valueOf(valeurs.size()), 2, RoundingMode.HALF_UP);
            stats.put(matiereId, new StatsMatiere(
                    moyenne,
                    Collections.min(valeurs),
                    Collections.max(valeurs)
            ));
        }
        return stats;
    }

    private BigDecimal calculerMoyenneClasseGenerale(List<Inscription> roster,
                                                      Map<Long, MoyennesEleve> moyennesRoster) {
        BigDecimal somme = BigDecimal.ZERO;
        int nombre = 0;
        for (Inscription membre : roster) {
            BigDecimal moyenne = moyennesRoster.get(membre.getId()).generale();
            if (moyenne != null) {
                somme = somme.add(moyenne);
                nombre++;
            }
        }
        return nombre == 0 ? null : somme.divide(BigDecimal.valueOf(nombre), 2, RoundingMode.HALF_UP);
    }

    private String calculerRang(BigDecimal moyenneCible, int effectif,
                                List<Inscription> roster, Map<Long, MoyennesEleve> moyennesRoster) {
        if (moyenneCible == null) {
            return "– / " + effectif;
        }
        long meilleures = 0;
        for (Inscription membre : roster) {
            BigDecimal moyenne = moyennesRoster.get(membre.getId()).generale();
            if (moyenne != null && moyenne.compareTo(moyenneCible) > 0) {
                meilleures++;
            }
        }
        int rang = (int) meilleures + 1;
        return rang + (rang == 1 ? "er" : "e") + " / " + effectif;
    }

    private String typeBadgeDecision(String decision) {
        if (decision == null) {
            return "neutre";
        }
        return switch (decision) {
            case "Tableau d'honneur", "Félicitations", "Encouragements" -> "succes";
            case "Avertissement travail" -> "danger";
            default -> "attention";
        };
    }

    private SelectionBulletinDto versSelection(Inscription inscription) {
        Eleve eleve = inscription.getEleve();
        return new SelectionBulletinDto(
                eleve.getId(),
                eleve.getNom(),
                eleve.getPrenom(),
                eleve.getCodeMassar(),
                inscription.getClasse().getNom()
        );
    }

    private List<ElementPaginationDto> construirePagination(int page, int totalPages) {
        if (totalPages <= 0) {
            return List.of();
        }
        if (totalPages <= 7) {
            List<ElementPaginationDto> elements = new ArrayList<>();
            for (int numero = 1; numero <= totalPages; numero++) {
                elements.add(ElementPaginationDto.page(numero));
            }
            return elements;
        }

        int courante = page + 1;
        List<ElementPaginationDto> elements = new ArrayList<>();
        if (courante <= 3) {
            elements.add(ElementPaginationDto.page(1));
            elements.add(ElementPaginationDto.page(2));
            elements.add(ElementPaginationDto.page(3));
            elements.add(ElementPaginationDto.ellipse());
            elements.add(ElementPaginationDto.page(totalPages));
        } else if (courante >= totalPages - 2) {
            elements.add(ElementPaginationDto.page(1));
            elements.add(ElementPaginationDto.ellipse());
            elements.add(ElementPaginationDto.page(totalPages - 2));
            elements.add(ElementPaginationDto.page(totalPages - 1));
            elements.add(ElementPaginationDto.page(totalPages));
        } else {
            elements.add(ElementPaginationDto.page(1));
            elements.add(ElementPaginationDto.ellipse());
            elements.add(ElementPaginationDto.page(courante - 1));
            elements.add(ElementPaginationDto.page(courante));
            elements.add(ElementPaginationDto.page(courante + 1));
            elements.add(ElementPaginationDto.ellipse());
            elements.add(ElementPaginationDto.page(totalPages));
        }
        return elements;
    }

    private AnneeScolaire anneeActive() {
        return anneeScolaireRepository.findByActiveTrue()
                .orElseThrow(() -> new IllegalStateException("Aucune année scolaire active"));
    }

    private String normaliserRecherche(String q) {
        if (q == null || q.isBlank()) {
            return null;
        }
        return q.trim();
    }

    private String nomFichierPdf(Eleve eleve, String classeNom, String anneeLibelle) {
        String base = "bulletin-" + classeNom + "-" + eleve.getPrenom() + "-" + eleve.getNom()
                + "-" + anneeLibelle + "-S" + semestre + ".pdf";
        String sansAccents = Normalizer.normalize(base, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return sansAccents
                .replaceAll("[^A-Za-z0-9._-]+", "-")
                .replaceAll("-+", "-");
    }

    private String formatNote(BigDecimal valeur) {
        BigDecimal reduite = valeur.stripTrailingZeros();
        if (reduite.scale() < 0) {
            reduite = reduite.setScale(0);
        }
        return reduite.toPlainString().replace('.', ',');
    }

    private String formatMoyenneClasse(BigDecimal valeur) {
        return valeur.setScale(1, RoundingMode.HALF_UP).toPlainString().replace('.', ',');
    }

    private String formatMoyenneGenerale(BigDecimal valeur) {
        return valeur.setScale(2, RoundingMode.HALF_UP).toPlainString().replace('.', ',');
    }

    private static final class Cumul {
        private BigDecimal somme = BigDecimal.ZERO;
        private BigDecimal coefficientTotal = BigDecimal.ZERO;

        private void ajouter(BigDecimal valeur, BigDecimal coefficient) {
            somme = somme.add(valeur.multiply(coefficient));
            coefficientTotal = coefficientTotal.add(coefficient);
        }

        private BigDecimal somme() {
            return somme;
        }

        private BigDecimal coefficientTotal() {
            return coefficientTotal;
        }
    }

    private record MoyennesEleve(Map<Long, BigDecimal> parMatiere, BigDecimal generale) {
    }

    private record StatsMatiere(BigDecimal moyenne, BigDecimal minimum, BigDecimal maximum) {
    }
}
