package com.gestionscolaire.service;

import com.gestionscolaire.dto.ElementPaginationDto;
import com.gestionscolaire.dto.EleveFormulaireDto;
import com.gestionscolaire.dto.EleveListeDto;
import com.gestionscolaire.dto.ListeElevesDto;
import com.gestionscolaire.dto.OptionClasseDto;
import com.gestionscolaire.dto.OptionStatutDto;
import com.gestionscolaire.dto.ParentNomDto;
import com.gestionscolaire.dto.ResultatEnregistrementEleve;
import com.gestionscolaire.entity.AnneeScolaire;
import com.gestionscolaire.entity.Classe;
import com.gestionscolaire.entity.Eleve;
import com.gestionscolaire.entity.Inscription;
import com.gestionscolaire.entity.Parent;
import com.gestionscolaire.entity.Role;
import com.gestionscolaire.entity.Sexe;
import com.gestionscolaire.entity.StatutInscription;
import com.gestionscolaire.entity.Utilisateur;
import com.gestionscolaire.exception.RegleMetierException;
import com.gestionscolaire.mapper.EleveMapper;
import com.gestionscolaire.repository.AnneeScolaireRepository;
import com.gestionscolaire.repository.ClasseRepository;
import com.gestionscolaire.repository.EleveRepository;
import com.gestionscolaire.repository.InscriptionRepository;
import com.gestionscolaire.repository.NoteRepository;
import com.gestionscolaire.repository.ParentRepository;
import com.gestionscolaire.repository.UtilisateurRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

@Service
@Transactional(readOnly = true)
public class EleveService {

    private static final int TAILLE_PAGE = 10;
    private static final int LOT_PARENTS = 500;
    private static final DateTimeFormatter FORMAT_DATE =
            DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);
    private static final List<String> NIVEAUX = List.of("1AC", "2AC", "3AC", "TC", "1BAC", "2BAC");

    private static final List<OptionStatutDto> OPTIONS_STATUT = List.of(
            new OptionStatutDto(StatutInscription.VALIDEE.name(), "Inscrit"),
            new OptionStatutDto(StatutInscription.EN_ATTENTE.name(), "En attente"),
            new OptionStatutDto(StatutInscription.INCOMPLET.name(), "Dossier incomplet"),
            new OptionStatutDto(StatutInscription.TRANSFERE.name(), "Transféré")
    );

    private final InscriptionRepository inscriptionRepository;
    private final ParentRepository parentRepository;
    private final ClasseRepository classeRepository;
    private final AnneeScolaireRepository anneeScolaireRepository;
    private final EleveRepository eleveRepository;
    private final UtilisateurRepository utilisateurRepository;
    private final NoteRepository noteRepository;
    private final EleveMapper eleveMapper;
    private final CsvElevesService csvElevesService;
    private final LocalDate dateDemo;

    public EleveService(InscriptionRepository inscriptionRepository,
                        ParentRepository parentRepository,
                        ClasseRepository classeRepository,
                        AnneeScolaireRepository anneeScolaireRepository,
                        EleveRepository eleveRepository,
                        UtilisateurRepository utilisateurRepository,
                        NoteRepository noteRepository,
                        EleveMapper eleveMapper,
                        CsvElevesService csvElevesService,
                        @Value("${app.demo.date:2026-12-14}") String dateDemoTexte) {
        this.inscriptionRepository = inscriptionRepository;
        this.parentRepository = parentRepository;
        this.classeRepository = classeRepository;
        this.anneeScolaireRepository = anneeScolaireRepository;
        this.eleveRepository = eleveRepository;
        this.utilisateurRepository = utilisateurRepository;
        this.noteRepository = noteRepository;
        this.eleveMapper = eleveMapper;
        this.csvElevesService = csvElevesService;
        this.dateDemo = LocalDate.parse(dateDemoTexte);
    }

    public ListeElevesDto listerEleves(String q, Long classeId, StatutInscription statut, int pageDemandee) {
        AnneeScolaire annee = anneeActive();
        String recherche = normaliserRecherche(q);
        int page = Math.max(pageDemandee, 0);

        Page<Inscription> resultat = inscriptionRepository.rechercherEleves(
                annee.getId(), recherche, classeId, statut, PageRequest.of(page, TAILLE_PAGE));
        if (resultat.getTotalPages() > 0 && page >= resultat.getTotalPages()) {
            page = resultat.getTotalPages() - 1;
            resultat = inscriptionRepository.rechercherEleves(
                    annee.getId(), recherche, classeId, statut, PageRequest.of(page, TAILLE_PAGE));
        }

        List<EleveListeDto> eleves = versDtos(resultat.getContent());
        long totalInscrits = inscriptionRepository.countByAnneeScolaireId(annee.getId());
        List<ElementPaginationDto> pagination = construirePagination(page, resultat.getTotalPages());

        return new ListeElevesDto(
                eleves,
                chargerOptionsClasses(annee.getId()),
                OPTIONS_STATUT,
                pagination,
                recherche,
                classeId,
                statut,
                page,
                resultat.getTotalPages(),
                resultat.getTotalElements(),
                totalInscrits,
                annee.getLibelle()
        );
    }

    public byte[] exporterCsv(String q, Long classeId, StatutInscription statut) {
        AnneeScolaire annee = anneeActive();
        List<Inscription> inscriptions = inscriptionRepository.rechercherTousEleves(
                annee.getId(), normaliserRecherche(q), classeId, statut);
        return csvElevesService.generer(versDtos(inscriptions));
    }

    public List<String> niveauxDisponibles() {
        return NIVEAUX;
    }

    public List<OptionClasseDto> classesDisponibles() {
        return chargerOptionsClasses(anneeActive().getId());
    }

    public EleveFormulaireDto preparerNouvelEleve() {
        return new EleveFormulaireDto();
    }

    public EleveFormulaireDto preparerModification(Long eleveId) {
        Eleve eleve = trouverEleve(eleveId);
        AnneeScolaire annee = anneeActive();
        Inscription inscription = trouverInscriptionActive(eleveId, annee);
        Parent parent = parentRepository.findByElevesId(eleveId).stream()
                .min(Comparator.comparing(Parent::getId))
                .orElse(null);

        EleveFormulaireDto formulaire = new EleveFormulaireDto();
        formulaire.setId(eleve.getId());
        formulaire.setNom(eleve.getNom());
        formulaire.setPrenom(eleve.getPrenom());
        formulaire.setDateNaissance(FORMAT_DATE.format(eleve.getDateNaissance()));
        formulaire.setCodeMassar(eleve.getCodeMassar());
        formulaire.setSexe(eleve.getSexe().name());
        formulaire.setNiveau(inscription.getClasse().getNiveau());
        formulaire.setClasseId(inscription.getClasse().getId());
        if (parent != null) {
            formulaire.setParentNomComplet(parent.getNomComplet());
            formulaire.setParentEmail(parent.getEmail());
        }
        return formulaire;
    }

    public Optional<String> nomParentExistant(String email) {
        if (email == null || email.isBlank()) {
            return Optional.empty();
        }
        return parentRepository.findByEmailIgnoreCase(email.trim()).map(Parent::getNomComplet);
    }

    /**
     * Crée dans une seule transaction : le compte inactif de l'élève, l'élève,
     * le parent (réutilisé ou créé avec son compte inactif) et l'inscription EN_ATTENTE.
     */
    @Transactional
    public ResultatEnregistrementEleve ajouterEleve(EleveFormulaireDto formulaire) {
        AnneeScolaire annee = anneeActive();
        DonneesValidees donnees = valider(formulaire, annee, null);

        Utilisateur compteEleve = utilisateurRepository.save(
                new Utilisateur(null, null, donnees.nom(), donnees.prenom(), Role.ELEVE, false));
        Eleve eleve = eleveRepository.save(
                new Eleve(donnees.nom(), donnees.prenom(), donnees.dateNaissance(), donnees.codeMassar(), donnees.sexe(), compteEleve));

        ParentResolu parentResolu = resoudreParent(donnees.parentEmail(), donnees.parentNomComplet());
        Parent parent = parentResolu.parent();
        parent.getEleves().add(eleve);
        parentRepository.save(parent);

        inscriptionRepository.save(
                new Inscription(eleve, donnees.classe(), annee, dateDemo, StatutInscription.EN_ATTENTE));

        return new ResultatEnregistrementEleve(eleve.getId(), eleve.getCodeMassar(),
                parentResolu.reutilise() ? parent.getNomComplet() : null);
    }

    /**
     * Met à jour l'élève, son compte inactif, son parent et éventuellement la classe
     * de l'inscription active. Le statut et la date d'inscription ne sont jamais modifiés.
     */
    @Transactional
    public ResultatEnregistrementEleve modifierEleve(Long eleveId, EleveFormulaireDto formulaire) {
        Eleve eleve = trouverEleve(eleveId);
        AnneeScolaire annee = anneeActive();
        Inscription inscription = trouverInscriptionActive(eleveId, annee);
        DonneesValidees donnees = valider(formulaire, annee, eleveId);

        boolean changementClasse = !inscription.getClasse().getId().equals(donnees.classe().getId());
        if (changementClasse && noteRepository.existsByInscriptionId(inscription.getId())) {
            throw new RegleMetierException("classeId",
                    "Impossible de changer la classe : cet élève possède déjà des notes dans son inscription.");
        }

        eleve.setNom(donnees.nom());
        eleve.setPrenom(donnees.prenom());
        eleve.setDateNaissance(donnees.dateNaissance());
        eleve.setCodeMassar(donnees.codeMassar());
        eleve.setSexe(donnees.sexe());
        if (eleve.getUtilisateur() != null) {
            Utilisateur compte = eleve.getUtilisateur();
            compte.setNom(donnees.nom());
            compte.setPrenom(donnees.prenom());
            utilisateurRepository.save(compte);
        }
        eleveRepository.save(eleve);

        if (changementClasse) {
            inscription.setClasse(donnees.classe());
            inscriptionRepository.save(inscription);
        }

        ParentResolu parentResolu = resoudreParent(donnees.parentEmail(), donnees.parentNomComplet());
        Parent nouveauParent = parentResolu.parent();

        // On ne touche qu'aux liens parent_eleve de cet élève, jamais aux parents eux-mêmes.
        for (Parent ancienParent : parentRepository.findByElevesId(eleveId)) {
            if (!ancienParent.getId().equals(nouveauParent.getId()) && ancienParent.getEleves().remove(eleve)) {
                parentRepository.save(ancienParent);
            }
        }
        if (nouveauParent.getEleves().add(eleve)) {
            parentRepository.save(nouveauParent);
        }

        return new ResultatEnregistrementEleve(eleve.getId(), eleve.getCodeMassar(),
                parentResolu.reutilise() ? nouveauParent.getNomComplet() : null);
    }

    private DonneesValidees valider(EleveFormulaireDto formulaire, AnneeScolaire annee, Long eleveId) {
        LocalDate dateNaissance = parserDateNaissance(formulaire.getDateNaissance());
        if (!dateNaissance.isBefore(dateDemo)) {
            throw new RegleMetierException("dateNaissance", "La date de naissance doit être dans le passé.");
        }

        Sexe sexe;
        if ("MASCULIN".equals(formulaire.getSexe())) {
            sexe = Sexe.MASCULIN;
        } else if ("FEMININ".equals(formulaire.getSexe())) {
            sexe = Sexe.FEMININ;
        } else {
            throw new RegleMetierException("sexe", "Le sexe sélectionné est invalide.");
        }

        String codeMassar = formulaire.getCodeMassar().trim().toUpperCase(Locale.ROOT);
        Optional<Eleve> eleveAvecCode = eleveRepository.findByCodeMassarIgnoreCase(codeMassar);
        if (eleveAvecCode.isPresent() && (eleveId == null || !eleveAvecCode.get().getId().equals(eleveId))) {
            throw new RegleMetierException("codeMassar", "Ce code Massar est déjà utilisé par un autre élève.");
        }

        if (formulaire.getClasseId() == null) {
            throw new RegleMetierException("classeId", "La classe est obligatoire.");
        }
        Classe classe = classeRepository.findById(formulaire.getClasseId())
                .orElseThrow(() -> new RegleMetierException("classeId", "La classe sélectionnée est introuvable."));
        if (!classe.getAnneeScolaire().getId().equals(annee.getId())) {
            throw new RegleMetierException("classeId", "La classe sélectionnée n'appartient pas à l'année scolaire active.");
        }
        if (!classe.getNiveau().equals(formulaire.getNiveau())) {
            throw new RegleMetierException("classeId", "La classe sélectionnée ne correspond pas au niveau choisi.");
        }

        String parentEmail = formulaire.getParentEmail().trim().toLowerCase(Locale.ROOT);
        boolean parentExiste = parentRepository.findByEmailIgnoreCase(parentEmail).isPresent();
        if (!parentExiste && utilisateurRepository.findByEmailIgnoreCase(parentEmail).isPresent()) {
            throw new RegleMetierException("parentEmail",
                    "Cet e-mail appartient déjà à un compte d'un autre rôle et ne peut pas être utilisé pour un parent.");
        }

        return new DonneesValidees(
                formulaire.getNom().trim(),
                formulaire.getPrenom().trim(),
                dateNaissance,
                codeMassar,
                sexe,
                classe,
                formulaire.getParentNomComplet().trim(),
                parentEmail
        );
    }

    private LocalDate parserDateNaissance(String texte) {
        try {
            return LocalDate.parse(texte, FORMAT_DATE);
        } catch (DateTimeParseException exception) {
            throw new RegleMetierException("dateNaissance", "La date de naissance n'est pas valide (jj/mm/aaaa).");
        }
    }

    private ParentResolu resoudreParent(String parentEmail, String parentNomComplet) {
        Optional<Parent> parentExistant = parentRepository.findByEmailIgnoreCase(parentEmail);
        if (parentExistant.isPresent()) {
            return new ParentResolu(parentExistant.get(), true);
        }

        NomParent nomParent = decouperNomComplet(parentNomComplet);
        Utilisateur compteParent = utilisateurRepository.save(
                new Utilisateur(null, null, nomParent.nom(), nomParent.prenom(), Role.PARENT, false));
        Parent parent = parentRepository.save(new Parent(parentNomComplet, parentEmail, compteParent));
        return new ParentResolu(parent, false);
    }

    private NomParent decouperNomComplet(String nomComplet) {
        String texte = nomComplet.trim().replaceAll("\\s+", " ");
        int espace = texte.indexOf(' ');
        if (espace < 0) {
            return new NomParent(texte, texte);
        }
        return new NomParent(texte.substring(espace + 1), texte.substring(0, espace));
    }

    private Eleve trouverEleve(Long eleveId) {
        return eleveRepository.findById(eleveId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Élève introuvable"));
    }

    private Inscription trouverInscriptionActive(Long eleveId, AnneeScolaire annee) {
        return inscriptionRepository.findByEleveIdAndAnneeScolaireId(eleveId, annee.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Inscription introuvable pour l'année scolaire active"));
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

    private List<OptionClasseDto> chargerOptionsClasses(Long anneeId) {
        return classeRepository.findByAnneeScolaireIdOrderByIdAsc(anneeId).stream()
                .map(classe -> new OptionClasseDto(classe.getId(), classe.getNom()))
                .toList();
    }

    private List<EleveListeDto> versDtos(List<Inscription> inscriptions) {
        if (inscriptions.isEmpty()) {
            return List.of();
        }
        List<Long> eleveIds = inscriptions.stream().map(i -> i.getEleve().getId()).toList();
        Map<Long, String> parents = chargerParentsParLots(eleveIds);

        return inscriptions.stream().map(inscription -> {
            EleveListeDto dto = eleveMapper.versListeDto(inscription);
            dto.setParentNomComplet(parents.get(inscription.getEleve().getId()));
            return dto;
        }).toList();
    }

    /**
     * Une seule requête par lot de 500 élèves : pas de requête supplémentaire par ligne.
     */
    private Map<Long, String> chargerParentsParLots(List<Long> eleveIds) {
        Map<Long, String> parents = new HashMap<>();
        for (int debut = 0; debut < eleveIds.size(); debut += LOT_PARENTS) {
            List<Long> lot = eleveIds.subList(debut, Math.min(debut + LOT_PARENTS, eleveIds.size()));
            for (ParentNomDto parent : parentRepository.trouverNomsParEleveIds(lot)) {
                parents.putIfAbsent(parent.getEleveId(), parent.getNomComplet());
            }
        }
        return parents;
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

    private record DonneesValidees(String nom, String prenom, LocalDate dateNaissance, String codeMassar,
                                   Sexe sexe, Classe classe, String parentNomComplet, String parentEmail) {
    }

    private record ParentResolu(Parent parent, boolean reutilise) {
    }

    private record NomParent(String prenom, String nom) {
    }
}
