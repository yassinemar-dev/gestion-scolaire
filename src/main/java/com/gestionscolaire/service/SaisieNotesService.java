package com.gestionscolaire.service;

import com.gestionscolaire.dto.LigneNoteDto;
import com.gestionscolaire.dto.NotesPageDto;
import com.gestionscolaire.dto.OptionClasseDto;
import com.gestionscolaire.dto.OptionEvaluationDto;
import com.gestionscolaire.dto.OptionMatiereDto;
import com.gestionscolaire.entity.AnneeScolaire;
import com.gestionscolaire.entity.Eleve;
import com.gestionscolaire.entity.Enseignant;
import com.gestionscolaire.entity.Enseignement;
import com.gestionscolaire.entity.Evaluation;
import com.gestionscolaire.entity.Inscription;
import com.gestionscolaire.entity.Note;
import com.gestionscolaire.entity.Role;
import com.gestionscolaire.entity.StatutInscription;
import com.gestionscolaire.exception.AccesRefuseException;
import com.gestionscolaire.repository.AnneeScolaireRepository;
import com.gestionscolaire.repository.EnseignantRepository;
import com.gestionscolaire.repository.EnseignementRepository;
import com.gestionscolaire.repository.EvaluationRepository;
import com.gestionscolaire.repository.InscriptionRepository;
import com.gestionscolaire.repository.NoteRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class SaisieNotesService {

    private static final Pattern MOTIF_NOTE = Pattern.compile("^[0-9]{1,2}(?:[.,][0-9]{1,2})?$");
    private static final BigDecimal NOTE_MAX = new BigDecimal("20");
    private static final String MESSAGE_FORMAT =
            "Note invalide : saisissez un nombre entre 0 et 20 (2 décimales maximum).";

    private final EnseignementRepository enseignementRepository;
    private final EvaluationRepository evaluationRepository;
    private final InscriptionRepository inscriptionRepository;
    private final NoteRepository noteRepository;
    private final EnseignantRepository enseignantRepository;
    private final AnneeScolaireRepository anneeScolaireRepository;
    private final LocalDate dateDemo;
    private final int semestre;

    public SaisieNotesService(EnseignementRepository enseignementRepository,
                              EvaluationRepository evaluationRepository,
                              InscriptionRepository inscriptionRepository,
                              NoteRepository noteRepository,
                              EnseignantRepository enseignantRepository,
                              AnneeScolaireRepository anneeScolaireRepository,
                              @Value("${app.demo.date:2026-12-14}") String dateDemoTexte,
                              @Value("${app.demo.semestre:1}") int semestre) {
        this.enseignementRepository = enseignementRepository;
        this.evaluationRepository = evaluationRepository;
        this.inscriptionRepository = inscriptionRepository;
        this.noteRepository = noteRepository;
        this.enseignantRepository = enseignantRepository;
        this.anneeScolaireRepository = anneeScolaireRepository;
        this.dateDemo = LocalDate.parse(dateDemoTexte);
        this.semestre = semestre;
    }

    public NotesPageDto preparerPage(Long classeId, Long matiereId, Long evaluationId, ComptePrincipal compte) {
        ContexteNotes contexte = resoudreContexte(classeId, matiereId, evaluationId, compte, false, false);

        List<Note> notes = noteRepository.trouverParEvaluation(contexte.evaluation().getId());
        Map<Long, String> valeurs = new LinkedHashMap<>();
        for (Note note : notes) {
            valeurs.put(note.getInscription().getId(), formatNote(note.getValeur()));
        }
        return construirePage(contexte, valeurs, Map.of(), false);
    }

    /**
     * Enregistre toutes les notes de l'évaluation dans une seule transaction.
     * L'évaluation est verrouillée pour sérialiser deux enregistrements simultanés
     * (double clic) : le second relit les notes du premier et reste idempotent.
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public NotesPageDto enregistrer(Long classeId, Long matiereId, Long evaluationId,
                                    Map<String, String> saisiesBrutes, ComptePrincipal compte) {
        if (classeId == null || matiereId == null || evaluationId == null) {
            throw new AccesRefuseException("Sélection incomplète.");
        }
        ContexteNotes contexte = resoudreContexte(classeId, matiereId, evaluationId, compte, true, true);

        Set<Long> inscriptionsAttendues = contexte.inscriptions().stream()
                .map(Inscription::getId)
                .collect(Collectors.toCollection(LinkedHashSet::new));

        Map<Long, String> brutes = new LinkedHashMap<>();
        Map<String, String> fournies = saisiesBrutes == null ? Map.of() : saisiesBrutes;
        for (Map.Entry<String, String> entree : fournies.entrySet()) {
            Long inscriptionId;
            try {
                inscriptionId = Long.valueOf(entree.getKey());
            } catch (NumberFormatException exception) {
                throw new AccesRefuseException("Identifiant d'inscription invalide.");
            }
            if (!inscriptionsAttendues.contains(inscriptionId)) {
                throw new AccesRefuseException("Une inscription ne correspond pas à la classe de l'évaluation.");
            }
            if (brutes.put(inscriptionId, entree.getValue() == null ? "" : entree.getValue()) != null) {
                throw new AccesRefuseException("Inscription présente en double.");
            }
        }
        if (!brutes.keySet().equals(inscriptionsAttendues)) {
            throw new AccesRefuseException("La liste des élèves est incomplète ou modifiée.");
        }

        Map<Long, BigDecimal> valeurs = new HashMap<>();
        Map<Long, String> erreurs = new LinkedHashMap<>();
        for (Inscription inscription : contexte.inscriptions()) {
            ValeurAnalysee analyse = analyserValeur(brutes.get(inscription.getId()));
            if (analyse.erreur() != null) {
                erreurs.put(inscription.getId(), analyse.erreur());
            } else if (analyse.valeur() != null) {
                valeurs.put(inscription.getId(), analyse.valeur());
            }
        }

        if (!erreurs.isEmpty()) {
            return construirePage(contexte, brutes, erreurs, false);
        }

        Map<Long, Note> notesExistantes = noteRepository.trouverParEvaluation(contexte.evaluation().getId()).stream()
                .collect(Collectors.toMap(note -> note.getInscription().getId(), Function.identity()));

        for (Inscription inscription : contexte.inscriptions()) {
            BigDecimal nouvelleValeur = valeurs.get(inscription.getId());
            Note noteExistante = notesExistantes.get(inscription.getId());

            if (nouvelleValeur == null) {
                if (noteExistante != null) {
                    noteRepository.delete(noteExistante);
                }
            } else if (noteExistante == null) {
                noteRepository.save(new Note(contexte.evaluation(), inscription, nouvelleValeur));
            } else if (noteExistante.getValeur().compareTo(nouvelleValeur) != 0) {
                noteExistante.setValeur(nouvelleValeur);
                noteRepository.save(noteExistante);
            }
        }
        noteRepository.flush();

        Map<Long, String> valeursEnregistrees = new LinkedHashMap<>();
        for (Inscription inscription : contexte.inscriptions()) {
            BigDecimal valeur = valeurs.get(inscription.getId());
            valeursEnregistrees.put(inscription.getId(), valeur == null ? "" : formatNote(valeur));
        }
        return construirePage(contexte, valeursEnregistrees, Map.of(), true);
    }

    private ContexteNotes resoudreContexte(Long classeId, Long matiereId, Long evaluationId,
                                           ComptePrincipal compte, boolean verrouillerEvaluation,
                                           boolean exigerEvaluation) {
        AnneeScolaire annee = anneeScolaireRepository.findByActiveTrue()
                .orElseThrow(() -> new IllegalStateException("Aucune année scolaire active"));

        Long enseignantId = null;
        if (compte.getRole() == Role.ENSEIGNANT) {
            Enseignant enseignant = enseignantRepository.findByUtilisateurId(compte.getId())
                    .orElseThrow(() -> new AccesRefuseException("Profil enseignant introuvable."));
            enseignantId = enseignant.getId();
        } else if (compte.getRole() != Role.ADMIN) {
            throw new AccesRefuseException("Accès refusé.");
        }

        List<Enseignement> accessibles = enseignementRepository.trouverPourSaisie(annee.getId(), enseignantId);
        if (accessibles.isEmpty()) {
            throw new AccesRefuseException("Aucun enseignement accessible.");
        }

        Enseignement enseignement;
        if (classeId != null) {
            List<Enseignement> deLaClasse = accessibles.stream()
                    .filter(e -> e.getClasse().getId().equals(classeId))
                    .toList();
            if (deLaClasse.isEmpty()) {
                throw new AccesRefuseException("Cette classe n'est pas accessible.");
            }
            if (matiereId != null) {
                enseignement = deLaClasse.stream()
                        .filter(e -> e.getMatiere().getId().equals(matiereId))
                        .findFirst()
                        .orElseThrow(() -> new AccesRefuseException("Cette matière n'est pas accessible pour cette classe."));
            } else {
                enseignement = deLaClasse.get(0);
            }
        } else {
            if (matiereId != null) {
                throw new AccesRefuseException("La classe doit être sélectionnée.");
            }
            enseignement = accessibles.get(0);
        }

        List<Evaluation> evaluations = evaluationRepository
                .findByEnseignementIdAndSemestreOrderByDateEvaluationAscIdAsc(enseignement.getId(), semestre);

        Evaluation evaluation;
        if (evaluationId != null) {
            if (verrouillerEvaluation) {
                evaluation = evaluationRepository.verrouillerParId(evaluationId)
                        .orElseThrow(() -> new AccesRefuseException("Cette évaluation n'est pas accessible."));
                if (!evaluation.getEnseignement().getId().equals(enseignement.getId())
                        || evaluation.getSemestre() != semestre) {
                    throw new AccesRefuseException("Cette évaluation n'appartient pas à l'enseignement sélectionné.");
                }
            } else {
                evaluation = evaluations.stream()
                        .filter(e -> e.getId().equals(evaluationId))
                        .findFirst()
                        .orElseThrow(() -> new AccesRefuseException("Cette évaluation n'appartient pas à l'enseignement sélectionné."));
            }
        } else {
            if (exigerEvaluation) {
                throw new AccesRefuseException("L'évaluation est obligatoire.");
            }
            evaluation = choisirEvaluationParDefaut(evaluations);
        }

        Map<Long, OptionClasseDto> classesParId = new LinkedHashMap<>();
        for (Enseignement accessible : accessibles) {
            classesParId.putIfAbsent(accessible.getClasse().getId(),
                    new OptionClasseDto(accessible.getClasse().getId(), accessible.getClasse().getNom()));
        }

        Map<Long, OptionMatiereDto> matieresParId = new LinkedHashMap<>();
        Long classeChoisieId = enseignement.getClasse().getId();
        for (Enseignement accessible : accessibles) {
            if (accessible.getClasse().getId().equals(classeChoisieId)) {
                matieresParId.putIfAbsent(accessible.getMatiere().getId(),
                        new OptionMatiereDto(accessible.getMatiere().getId(), accessible.getMatiere().getNom()));
            }
        }

        List<OptionEvaluationDto> evaluationsDto = evaluations.stream()
                .map(e -> new OptionEvaluationDto(e.getId(), libelleEvaluation(e)))
                .toList();

        List<Inscription> inscriptions = inscriptionRepository
                .trouverPourSaisieNotes(classeChoisieId, annee.getId()).stream()
                .filter(i -> i.getStatut() != StatutInscription.TRANSFERE)
                .toList();

        return new ContexteNotes(
                List.copyOf(classesParId.values()),
                List.copyOf(matieresParId.values()),
                evaluationsDto,
                enseignement,
                evaluation,
                inscriptions
        );
    }

    private Evaluation choisirEvaluationParDefaut(List<Evaluation> evaluations) {
        Evaluation choix = null;
        for (Evaluation evaluation : evaluations) {
            if (!evaluation.getDateEvaluation().isAfter(dateDemo)) {
                choix = evaluation;
            }
        }
        if (choix == null && !evaluations.isEmpty()) {
            choix = evaluations.get(evaluations.size() - 1);
        }
        if (choix == null) {
            throw new AccesRefuseException("Aucune évaluation disponible pour cet enseignement.");
        }
        return choix;
    }

    private NotesPageDto construirePage(ContexteNotes contexte, Map<Long, String> saisies,
                                        Map<Long, String> erreurs, boolean enregistrementEffectue) {
        List<LigneNoteDto> lignes = new ArrayList<>();
        int notesSaisies = 0;
        BigDecimal somme = BigDecimal.ZERO;

        for (Inscription inscription : contexte.inscriptions()) {
            String brute = saisies.getOrDefault(inscription.getId(), "");
            if (brute == null) {
                brute = "";
            }
            ValeurAnalysee analyse = analyserValeur(brute);
            if (analyse.erreur() == null && analyse.valeur() != null) {
                notesSaisies++;
                somme = somme.add(analyse.valeur());
            }
            Eleve eleve = inscription.getEleve();
            lignes.add(new LigneNoteDto(
                    inscription.getId(),
                    eleve.getId(),
                    eleve.getNom(),
                    eleve.getPrenom(),
                    eleve.getCodeMassar(),
                    brute,
                    erreurs.get(inscription.getId())
            ));
        }

        String moyenneProvisoire = notesSaisies == 0
                ? null
                : formatNote(somme.divide(BigDecimal.valueOf(notesSaisies), 2, RoundingMode.HALF_UP));

        return new NotesPageDto(
                contexte.classes(),
                contexte.matieres(),
                contexte.evaluations(),
                contexte.enseignement().getClasse().getId(),
                contexte.enseignement().getMatiere().getId(),
                contexte.evaluation().getId(),
                contexte.enseignement().getClasse().getNom(),
                contexte.enseignement().getMatiere().getNom(),
                libelleEvaluation(contexte.evaluation()),
                formatNote(contexte.evaluation().getCoefficient()),
                lignes,
                notesSaisies,
                lignes.size(),
                moyenneProvisoire,
                !erreurs.isEmpty(),
                enregistrementEffectue
        );
    }

    private ValeurAnalysee analyserValeur(String brute) {
        String texte = brute == null ? "" : brute.trim();
        if (texte.isEmpty()) {
            return new ValeurAnalysee(null, null);
        }
        if (!MOTIF_NOTE.matcher(texte).matches()) {
            return new ValeurAnalysee(null, MESSAGE_FORMAT);
        }
        BigDecimal valeur = new BigDecimal(texte.replace(',', '.')).setScale(2, RoundingMode.HALF_UP);
        if (valeur.compareTo(NOTE_MAX) > 0) {
            return new ValeurAnalysee(null, "La note ne peut pas dépasser 20.");
        }
        return new ValeurAnalysee(valeur, null);
    }

    private String formatNote(BigDecimal valeur) {
        if (valeur == null) {
            return "";
        }
        return valeur.stripTrailingZeros().toPlainString().replace('.', ',');
    }

    private String libelleEvaluation(Evaluation evaluation) {
        return evaluation.getLibelle() + " – S" + evaluation.getSemestre();
    }

    private record ContexteNotes(List<OptionClasseDto> classes,
                                 List<OptionMatiereDto> matieres,
                                 List<OptionEvaluationDto> evaluations,
                                 Enseignement enseignement,
                                 Evaluation evaluation,
                                 List<Inscription> inscriptions) {
    }

    private record ValeurAnalysee(BigDecimal valeur, String erreur) {
    }
}
