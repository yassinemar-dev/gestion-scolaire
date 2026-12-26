package com.gestionscolaire.service;

import com.gestionscolaire.dto.ProgressionClasseDto;
import com.gestionscolaire.dto.SeanceJourDto;
import com.gestionscolaire.dto.TableauBordEnseignantDto;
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
import com.gestionscolaire.repository.AnneeScolaireRepository;
import com.gestionscolaire.repository.EnseignantRepository;
import com.gestionscolaire.repository.EnseignementRepository;
import com.gestionscolaire.repository.EvaluationRepository;
import com.gestionscolaire.repository.InscriptionRepository;
import com.gestionscolaire.repository.NoteRepository;
import com.gestionscolaire.repository.SeanceRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Calcule le tableau de bord d'un enseignant à partir de ses propres
 * enseignements de l'année active. Aucune donnée d'un autre enseignant
 * n'est chargée.
 */
@Service
@Transactional(readOnly = true)
public class DashboardEnseignantService {

    private static final DateTimeFormatter FORMAT_DATE =
            DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.FRENCH);
    private static final DateTimeFormatter FORMAT_HEURE = DateTimeFormatter.ofPattern("HH:mm");

    private final AnneeScolaireRepository anneeScolaireRepository;
    private final EnseignantRepository enseignantRepository;
    private final EnseignementRepository enseignementRepository;
    private final EvaluationRepository evaluationRepository;
    private final InscriptionRepository inscriptionRepository;
    private final NoteRepository noteRepository;
    private final SeanceRepository seanceRepository;
    private final LocalDate dateDemo;
    private final int semestre;
    private final List<String> ordreClasses;

    public DashboardEnseignantService(AnneeScolaireRepository anneeScolaireRepository,
                                      EnseignantRepository enseignantRepository,
                                      EnseignementRepository enseignementRepository,
                                      EvaluationRepository evaluationRepository,
                                      InscriptionRepository inscriptionRepository,
                                      NoteRepository noteRepository,
                                      SeanceRepository seanceRepository,
                                      @Value("${app.demo.date:2026-12-14}") String dateDemoTexte,
                                      @Value("${app.demo.semestre:1}") int semestre,
                                      @Value("${app.demo.ordre-classes-enseignant:}") String ordreClassesTexte) {
        this.anneeScolaireRepository = anneeScolaireRepository;
        this.enseignantRepository = enseignantRepository;
        this.enseignementRepository = enseignementRepository;
        this.evaluationRepository = evaluationRepository;
        this.inscriptionRepository = inscriptionRepository;
        this.noteRepository = noteRepository;
        this.seanceRepository = seanceRepository;
        this.dateDemo = LocalDate.parse(dateDemoTexte);
        this.semestre = semestre;
        this.ordreClasses = ordreClassesTexte == null || ordreClassesTexte.isBlank()
                ? List.of()
                : java.util.Arrays.stream(ordreClassesTexte.split(","))
                .map(String::trim)
                .filter(nom -> !nom.isEmpty())
                .toList();
    }

    public TableauBordEnseignantDto charger(ComptePrincipal compte) {
        if (compte == null || compte.getRole() != Role.ENSEIGNANT) {
            throw new AccesRefuseException("Accès refusé.");
        }
        AnneeScolaire annee = anneeScolaireRepository.findByActiveTrue()
                .orElseThrow(() -> new IllegalStateException("Aucune année scolaire active"));
        Enseignant enseignant = enseignantRepository.findByUtilisateurId(compte.getId())
                .orElseThrow(() -> new AccesRefuseException("Profil enseignant introuvable."));

        List<Enseignement> enseignements = enseignementRepository
                .trouverPourSaisie(annee.getId(), enseignant.getId());
        Map<Long, Classe> classesParId = new LinkedHashMap<>();
        Map<Long, Matiere> matieresParId = new LinkedHashMap<>();
        for (Enseignement enseignement : enseignements) {
            classesParId.putIfAbsent(enseignement.getClasse().getId(), enseignement.getClasse());
            matieresParId.putIfAbsent(enseignement.getMatiere().getId(), enseignement.getMatiere());
        }
        List<Classe> classes = ordonnerClasses(classesParId.values());
        List<Matiere> matieres = matieresParId.values().stream()
                .sorted(Comparator.comparingInt(Matiere::getOrdre))
                .toList();
        String listeClasses = classes.stream()
                .map(Classe::getNom)
                .collect(Collectors.joining(", "));
        String sousTitre = formaterDate(dateDemo);
        if (!matieres.isEmpty()) {
            sousTitre += " · " + matieres.stream().map(Matiere::getNom).collect(Collectors.joining(", "));
        }

        Map<Long, Long> effectifsParClasse = new HashMap<>();
        for (Object[] ligne : inscriptionRepository.compterEffectifsParClasseEnseignant(
                annee.getId(), enseignant.getId(), StatutInscription.TRANSFERE)) {
            if (ligne != null && ligne.length >= 2) {
                effectifsParClasse.put(nombre(ligne[0]), nombre(ligne[1]));
            }
        }
        long elevesSuivis = classesParId.keySet().stream()
                .mapToLong(classeId -> effectifsParClasse.getOrDefault(classeId, 0L))
                .sum();

        List<Evaluation> evaluations = evaluationRepository
                .trouverPourEnseignantEtSemestre(annee.getId(), enseignant.getId(), semestre).stream()
                .filter(evaluation -> !evaluation.getDateEvaluation().isAfter(dateDemo))
                .toList();
        Map<Long, AgregatNotes> notesParEvaluation = new HashMap<>();
        Map<Long, Map<Long, BigDecimal>> notesParEvaluationEtInscription = new HashMap<>();
        for (Object[] ligne : noteRepository.trouverNotesParEvaluationEtInscriptionEnseignant(
                annee.getId(), enseignant.getId(), semestre, StatutInscription.TRANSFERE)) {
            if (ligne != null && ligne.length >= 3) {
                Long evaluationId = nombre(ligne[0]);
                Long inscriptionId = nombre(ligne[1]);
                BigDecimal valeur = decimal(ligne[2]);
                notesParEvaluationEtInscription
                        .computeIfAbsent(evaluationId, cle -> new HashMap<>())
                        .put(inscriptionId, valeur);
                AgregatNotes existant = notesParEvaluation.getOrDefault(
                        evaluationId, new AgregatNotes(0, BigDecimal.ZERO));
                notesParEvaluation.put(evaluationId,
                        new AgregatNotes(existant.nombre() + 1, existant.somme().add(valeur)));
            }
        }

        long evaluationsASaisir = 0;
        LinkedHashSet<String> libellesEnCours = new LinkedHashSet<>();
        Map<Long, Evaluation> derniereParClasse = new LinkedHashMap<>();
        Map<Long, List<Evaluation>> evaluationsParEnseignement = new HashMap<>();

        for (Evaluation evaluation : evaluations) {
            Long classeId = evaluation.getEnseignement().getClasse().getId();
            evaluationsParEnseignement
                    .computeIfAbsent(evaluation.getEnseignement().getId(), cle -> new ArrayList<>())
                    .add(evaluation);
            Evaluation existante = derniereParClasse.get(classeId);
            if (existante == null
                    || evaluation.getDateEvaluation().isAfter(existante.getDateEvaluation())
                    || (evaluation.getDateEvaluation().equals(existante.getDateEvaluation())
                    && evaluation.getId() > existante.getId())) {
                derniereParClasse.put(classeId, evaluation);
            }

            int total = effectifsParClasse.getOrDefault(classeId, 0L).intValue();
            int notes = (int) agregat(notesParEvaluation, evaluation.getId()).nombre();
            if (total > 0 && notes < total) {
                evaluationsASaisir++;
                libellesEnCours.add(evaluation.getLibelle());
            }
        }

        String sousTitreEvaluations;
        String typeSousTitreEvaluations;
        if (evaluationsASaisir > 0) {
            sousTitreEvaluations = libellesEnCours.size() == 1
                    ? libellesEnCours.iterator().next() + " en cours"
                    : "Évaluations en cours";
            typeSousTitreEvaluations = "baisse";
        } else {
            sousTitreEvaluations = "Toutes les notes sont saisies";
            typeSousTitreEvaluations = "stable";
        }

        List<ProgressionClasseDto> progressions = new ArrayList<>();
        List<Evaluation> dernieresEvaluations = new ArrayList<>();
        LinkedHashSet<String> libellesProgression = new LinkedHashSet<>();
        for (Classe classe : classes) {
            Evaluation derniere = derniereParClasse.get(classe.getId());
            if (derniere == null) {
                continue;
            }
            dernieresEvaluations.add(derniere);
            libellesProgression.add(derniere.getLibelle());
            int total = effectifsParClasse.getOrDefault(classe.getId(), 0L).intValue();
            int notes = (int) Math.min(Integer.MAX_VALUE, agregat(notesParEvaluation, derniere.getId()).nombre());
            int pourcentage = total <= 0 ? 0 : (int) Math.round(notes * 100.0 / total);
            pourcentage = Math.max(0, Math.min(100, pourcentage));
            String styleBarre;
            if (notes == 0) {
                styleBarre = "vide";
            } else if (total > 0 && notes >= total) {
                styleBarre = "termine";
            } else if (pourcentage < 50) {
                styleBarre = "faible";
            } else {
                styleBarre = "encours";
            }
            progressions.add(new ProgressionClasseDto(
                    classe.getId(),
                    classe.getNom(),
                    derniere.getEnseignement().getMatiere().getId(),
                    derniere.getEnseignement().getMatiere().getNom(),
                    derniere.getId(),
                    notes,
                    total,
                    pourcentage,
                    styleBarre
            ));
        }

        String titreProgression = libellesProgression.size() == 1
                ? "Saisie des notes – " + libellesProgression.iterator().next()
                : "Saisie des notes";
        ProgressionClasseDto cible = null;
        int meilleurNombre = -1;
        for (ProgressionClasseDto progression : progressions) {
            if (progression.getNotes() < progression.getTotal() && progression.getNotes() > meilleurNombre) {
                cible = progression;
                meilleurNombre = progression.getNotes();
            }
        }
        if (cible == null && !progressions.isEmpty()) {
            cible = progressions.get(0);
        }
        String urlSaisir = cible == null
                ? null
                : "/enseignant/notes?classe=" + cible.getClasseId()
                + "&matiere=" + cible.getMatiereId()
                + "&evaluation=" + cible.getEvaluationId();

        BigDecimal sommeMoyenneGenerale = BigDecimal.ZERO;
        long nombreMoyenneGenerale = 0;
        for (Evaluation derniere : dernieresEvaluations) {
            AgregatNotes agregatDernier = agregat(notesParEvaluation, derniere.getId());
            sommeMoyenneGenerale = sommeMoyenneGenerale.add(agregatDernier.somme());
            nombreMoyenneGenerale += agregatDernier.nombre();
        }

        BigDecimal sommeDerniereComparaison = BigDecimal.ZERO;
        BigDecimal sommePrecedenteComparaison = BigDecimal.ZERO;
        long nombreComparaison = 0;
        LinkedHashSet<String> libellesPrecedentes = new LinkedHashSet<>();

        for (Evaluation derniere : dernieresEvaluations) {
            Evaluation precedente = evaluationPrecedente(derniere, evaluationsParEnseignement);
            if (precedente == null) {
                continue;
            }
            Map<Long, BigDecimal> notesDerniere = notesParEvaluationEtInscription.get(derniere.getId());
            Map<Long, BigDecimal> notesPrecedente = notesParEvaluationEtInscription.get(precedente.getId());
            if (notesDerniere == null || notesPrecedente == null) {
                continue;
            }
            boolean paireTrouvee = false;
            for (Map.Entry<Long, BigDecimal> note : notesDerniere.entrySet()) {
                BigDecimal valeurPrecedente = notesPrecedente.get(note.getKey());
                if (valeurPrecedente == null) {
                    continue;
                }
                sommeDerniereComparaison = sommeDerniereComparaison.add(note.getValue());
                sommePrecedenteComparaison = sommePrecedenteComparaison.add(valeurPrecedente);
                nombreComparaison++;
                paireTrouvee = true;
            }
            if (paireTrouvee) {
                libellesPrecedentes.add(precedente.getLibelle());
            }
        }

        String moyenneGenerale = "–";
        String comparaisonMoyenne = null;
        String tendanceMoyenne = null;
        if (nombreMoyenneGenerale > 0) {
            BigDecimal moyenneDerniere = sommeMoyenneGenerale.divide(
                    BigDecimal.valueOf(nombreMoyenneGenerale), 4, RoundingMode.HALF_UP);
            moyenneGenerale = formaterUnDecimal(moyenneDerniere);
            if (nombreComparaison > 0) {
                BigDecimal moyenneDerniereComparaison = sommeDerniereComparaison.divide(
                        BigDecimal.valueOf(nombreComparaison), 4, RoundingMode.HALF_UP);
                BigDecimal moyennePrecedente = sommePrecedenteComparaison.divide(
                        BigDecimal.valueOf(nombreComparaison), 4, RoundingMode.HALF_UP);
                BigDecimal ecart = moyenneDerniereComparaison
                        .subtract(moyennePrecedente)
                        .setScale(1, RoundingMode.HALF_UP);
                String libellePrecedent = libellesPrecedentes.size() == 1
                        ? minusculeInitiale(libellesPrecedentes.iterator().next())
                        : "l'évaluation précédente";
                if (ecart.signum() > 0) {
                    tendanceMoyenne = "hausse";
                    comparaisonMoyenne = formaterUnDecimal(ecart) + " vs " + libellePrecedent;
                } else if (ecart.signum() < 0) {
                    tendanceMoyenne = "baisse";
                    comparaisonMoyenne = formaterUnDecimal(ecart.abs()) + " vs " + libellePrecedent;
                } else {
                    tendanceMoyenne = "stable";
                    comparaisonMoyenne = "Stable vs " + libellePrecedent;
                }
            }
        }

        JourSemaine jour = jourSemaine(dateDemo);
        List<SeanceJourDto> seances = jour == null
                ? List.of()
                : seanceRepository.trouverPourEnseignantEtJour(annee.getId(), enseignant.getId(), jour).stream()
                .map(this::versSeanceJour)
                .toList();
        String nombreSeances = seances.size() + (seances.size() > 1 ? " séances" : " séance");

        return new TableauBordEnseignantDto(
                sousTitre,
                classesParId.size(),
                formaterNombre(classesParId.size()),
                listeClasses,
                elevesSuivis,
                formaterNombre(elevesSuivis),
                evaluationsASaisir,
                formaterNombre(evaluationsASaisir),
                sousTitreEvaluations,
                typeSousTitreEvaluations,
                moyenneGenerale,
                comparaisonMoyenne,
                tendanceMoyenne,
                nombreSeances,
                seances,
                titreProgression,
                urlSaisir,
                List.copyOf(progressions)
        );
    }

    private List<Classe> ordonnerClasses(java.util.Collection<Classe> classes) {
        return classes.stream()
                .sorted(Comparator
                        .comparingInt((Classe classe) -> {
                            int index = ordreClasses.indexOf(classe.getNom());
                            return index < 0 ? Integer.MAX_VALUE : index;
                        })
                        .thenComparing(Classe::getNom)
                        .thenComparing(Classe::getId))
                .toList();
    }

    private Evaluation evaluationPrecedente(Evaluation derniere, Map<Long, List<Evaluation>> parEnseignement) {
        List<Evaluation> evaluations = parEnseignement.getOrDefault(derniere.getEnseignement().getId(), List.of());
        for (int index = 0; index < evaluations.size(); index++) {
            if (evaluations.get(index).getId().equals(derniere.getId())) {
                return index > 0 ? evaluations.get(index - 1) : null;
            }
        }
        return null;
    }

    private SeanceJourDto versSeanceJour(Seance seance) {
        return new SeanceJourDto(
                seance.getId(),
                FORMAT_HEURE.format(seance.getHeureDebut()) + "–" + FORMAT_HEURE.format(seance.getHeureFin()),
                seance.getEnseignement().getClasse().getNom(),
                seance.getSalle()
        );
    }

    private AgregatNotes agregat(Map<Long, AgregatNotes> notesParEvaluation, Long evaluationId) {
        return notesParEvaluation.getOrDefault(evaluationId, new AgregatNotes(0, BigDecimal.ZERO));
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

    private String formaterDate(LocalDate date) {
        String texte = FORMAT_DATE.format(date);
        return texte.isEmpty() ? texte : Character.toUpperCase(texte.charAt(0)) + texte.substring(1);
    }

    private String formaterUnDecimal(BigDecimal valeur) {
        return valeur.setScale(1, RoundingMode.HALF_UP).toPlainString().replace('.', ',');
    }

    private String minusculeInitiale(String texte) {
        if (texte == null || texte.isEmpty()) {
            return texte;
        }
        return Character.toLowerCase(texte.charAt(0)) + texte.substring(1);
    }

    private Long nombre(Object valeur) {
        if (valeur instanceof Number nombre) {
            return nombre.longValue();
        }
        return Long.parseLong(String.valueOf(valeur));
    }

    private BigDecimal decimal(Object valeur) {
        if (valeur == null) {
            return BigDecimal.ZERO;
        }
        if (valeur instanceof BigDecimal decimal) {
            return decimal;
        }
        return new BigDecimal(String.valueOf(valeur));
    }

    private String formaterNombre(long valeur) {
        return String.valueOf(valeur).replaceAll("(\\d)(?=(\\d{3})+$)", "$1 ");
    }

    private record AgregatNotes(long nombre, BigDecimal somme) {
    }
}
