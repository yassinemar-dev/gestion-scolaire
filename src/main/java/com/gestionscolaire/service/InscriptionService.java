package com.gestionscolaire.service;

import com.gestionscolaire.dto.InscriptionRecenteDto;
import com.gestionscolaire.dto.InscriptionsPageDto;
import com.gestionscolaire.dto.OptionAnneeDto;
import com.gestionscolaire.dto.OptionClasseDto;
import com.gestionscolaire.dto.OptionEleveDto;
import com.gestionscolaire.dto.ResultatInscriptionDto;
import com.gestionscolaire.entity.AnneeScolaire;
import com.gestionscolaire.entity.Classe;
import com.gestionscolaire.entity.Eleve;
import com.gestionscolaire.entity.Inscription;
import com.gestionscolaire.entity.StatutInscription;
import com.gestionscolaire.exception.RegleMetierException;
import com.gestionscolaire.repository.AnneeScolaireRepository;
import com.gestionscolaire.repository.ClasseRepository;
import com.gestionscolaire.repository.EleveRepository;
import com.gestionscolaire.repository.InscriptionRepository;
import com.gestionscolaire.repository.NoteRepository;
import com.gestionscolaire.repository.ParentRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
@Transactional(readOnly = true)
public class InscriptionService {

    private static final List<StatutInscription> STATUTS_NON_INSCRIPTIBLES =
            List.of(StatutInscription.VALIDEE, StatutInscription.TRANSFERE);

    private final InscriptionRepository inscriptionRepository;
    private final EleveRepository eleveRepository;
    private final ClasseRepository classeRepository;
    private final AnneeScolaireRepository anneeScolaireRepository;
    private final ParentRepository parentRepository;
    private final NoteRepository noteRepository;
    private final LocalDate dateDemo;

    public InscriptionService(InscriptionRepository inscriptionRepository,
                              EleveRepository eleveRepository,
                              ClasseRepository classeRepository,
                              AnneeScolaireRepository anneeScolaireRepository,
                              ParentRepository parentRepository,
                              NoteRepository noteRepository,
                              @Value("${app.demo.date:2026-12-14}") String dateDemoTexte) {
        this.inscriptionRepository = inscriptionRepository;
        this.eleveRepository = eleveRepository;
        this.classeRepository = classeRepository;
        this.anneeScolaireRepository = anneeScolaireRepository;
        this.parentRepository = parentRepository;
        this.noteRepository = noteRepository;
        this.dateDemo = LocalDate.parse(dateDemoTexte);
    }

    public InscriptionsPageDto preparerPage(Long anneeIdDemandee, Long eleveIdSelectionne, Long classeIdSelectionnee) {
        AnneeScolaire annee = anneeIdDemandee == null
                ? null
                : anneeScolaireRepository.findById(anneeIdDemandee).orElse(null);

        List<OptionEleveDto> eleves = annee == null ? List.of() : eleveRepository
                .trouverInscriptibles(annee.getId(), STATUTS_NON_INSCRIPTIBLES).stream()
                .map(eleve -> new OptionEleveDto(eleve.getId(),
                        eleve.getPrenom() + " " + eleve.getNom() + " — " + eleve.getCodeMassar()))
                .toList();

        List<OptionClasseDto> classes = annee == null ? List.of() : classeRepository
                .findByAnneeScolaireIdOrderByIdAsc(annee.getId()).stream()
                .map(classe -> new OptionClasseDto(classe.getId(), classe.getNom()))
                .toList();

        List<OptionAnneeDto> annees = anneeScolaireRepository.findAllByOrderByDateDebutDesc().stream()
                .map(a -> new OptionAnneeDto(a.getId(), a.getLibelle()))
                .toList();

        List<InscriptionRecenteDto> recentes = inscriptionRepository
                .rechercherRecentes(PageRequest.of(0, 5)).stream()
                .map(this::versRecente)
                .toList();

        return new InscriptionsPageDto(eleves, classes, annees, recentes,
                annee == null ? null : annee.getId(), eleveIdSelectionne, classeIdSelectionnee);
    }

    /**
     * Valide l'inscription d'un élève pour l'année choisie.
     * Le verrou pessimiste sur l'élève sérialise deux requêtes simultanées
     * (double clic) : la seconde voit l'inscription déjà validée et est refusée proprement.
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ResultatInscriptionDto inscrire(Long eleveId, Long classeId, Long anneeId) {
        if (anneeId == null) {
            throw new RegleMetierException("anneeId", "L'année scolaire est obligatoire.");
        }
        AnneeScolaire annee = anneeScolaireRepository.findById(anneeId)
                .orElseThrow(() -> new RegleMetierException("anneeId", "L'année scolaire sélectionnée est introuvable."));

        if (classeId == null) {
            throw new RegleMetierException("classeId", "La classe est obligatoire.");
        }
        Classe classe = classeRepository.findById(classeId)
                .orElseThrow(() -> new RegleMetierException("classeId", "La classe sélectionnée est introuvable."));
        if (!classe.getAnneeScolaire().getId().equals(annee.getId())) {
            throw new RegleMetierException("classeId", "La classe sélectionnée n'appartient pas à l'année scolaire choisie.");
        }

        if (eleveId == null) {
            throw new RegleMetierException("eleveId", "L'élève est obligatoire.");
        }
        Eleve eleve = eleveRepository.verrouillerParId(eleveId)
                .orElseThrow(() -> new RegleMetierException("eleveId", "L'élève sélectionné est introuvable."));

        Optional<Inscription> existante = inscriptionRepository
                .findByEleveIdAndAnneeScolaireId(eleveId, annee.getId());

        Inscription inscription;
        boolean creation = existante.isEmpty();

        if (creation) {
            inscription = new Inscription(eleve, classe, annee, dateDemo, StatutInscription.VALIDEE);
        } else {
            inscription = existante.get();
            switch (inscription.getStatut()) {
                case VALIDEE -> throw new RegleMetierException(null,
                        "Cet élève est déjà inscrit et validé pour l'année " + annee.getLibelle() + ".");
                case TRANSFERE -> throw new RegleMetierException(null,
                        "Cet élève est transféré pour l'année " + annee.getLibelle() + " et ne peut pas être réinscrit.");
                case INCOMPLET -> {
                    if (parentRepository.findByElevesId(eleveId).isEmpty()) {
                        throw new RegleMetierException(null,
                                "Impossible de valider l'inscription : aucun parent n'est rattaché à cet élève.");
                    }
                }
                case EN_ATTENTE -> {
                    // Validation possible sans condition supplémentaire.
                }
            }

            boolean changementClasse = !inscription.getClasse().getId().equals(classe.getId());
            if (changementClasse && noteRepository.existsByInscriptionId(inscription.getId())) {
                throw new RegleMetierException("classeId",
                        "Impossible de changer la classe : cette inscription possède déjà des notes.");
            }

            inscription.setClasse(classe);
            inscription.setStatut(StatutInscription.VALIDEE);
            inscription.setDateInscription(dateDemo);
        }

        inscriptionRepository.saveAndFlush(inscription);
        return new ResultatInscriptionDto(eleve.getPrenom() + " " + eleve.getNom(),
                classe.getNom(), annee.getLibelle(), creation);
    }

    private InscriptionRecenteDto versRecente(Inscription inscription) {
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
}
