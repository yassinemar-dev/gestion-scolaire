package com.gestionscolaire.service;

import com.gestionscolaire.dto.ElementPaginationDto;
import com.gestionscolaire.dto.EleveListeDto;
import com.gestionscolaire.dto.ListeElevesDto;
import com.gestionscolaire.dto.OptionClasseDto;
import com.gestionscolaire.dto.OptionStatutDto;
import com.gestionscolaire.dto.ParentNomDto;
import com.gestionscolaire.entity.AnneeScolaire;
import com.gestionscolaire.entity.Inscription;
import com.gestionscolaire.entity.StatutInscription;
import com.gestionscolaire.mapper.EleveMapper;
import com.gestionscolaire.repository.AnneeScolaireRepository;
import com.gestionscolaire.repository.ClasseRepository;
import com.gestionscolaire.repository.InscriptionRepository;
import com.gestionscolaire.repository.ParentRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional(readOnly = true)
public class EleveService {

    private static final int TAILLE_PAGE = 10;
    private static final int LOT_PARENTS = 500;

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
    private final EleveMapper eleveMapper;
    private final CsvElevesService csvElevesService;

    public EleveService(InscriptionRepository inscriptionRepository,
                        ParentRepository parentRepository,
                        ClasseRepository classeRepository,
                        AnneeScolaireRepository anneeScolaireRepository,
                        EleveMapper eleveMapper,
                        CsvElevesService csvElevesService) {
        this.inscriptionRepository = inscriptionRepository;
        this.parentRepository = parentRepository;
        this.classeRepository = classeRepository;
        this.anneeScolaireRepository = anneeScolaireRepository;
        this.eleveMapper = eleveMapper;
        this.csvElevesService = csvElevesService;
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
}
