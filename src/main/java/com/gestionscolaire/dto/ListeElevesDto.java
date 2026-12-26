package com.gestionscolaire.dto;

import com.gestionscolaire.entity.StatutInscription;

import java.util.List;

public class ListeElevesDto {

    private final List<EleveListeDto> eleves;
    private final List<OptionClasseDto> classes;
    private final List<OptionStatutDto> statuts;
    private final List<ElementPaginationDto> pagination;
    private final String q;
    private final Long classeId;
    private final StatutInscription statut;
    private final int page;
    private final int totalPages;
    private final long totalElements;
    private final long totalInscrits;
    private final String anneeLibelle;

    public ListeElevesDto(List<EleveListeDto> eleves, List<OptionClasseDto> classes,
                          List<OptionStatutDto> statuts, List<ElementPaginationDto> pagination,
                          String q, Long classeId, StatutInscription statut, int page,
                          int totalPages, long totalElements, long totalInscrits, String anneeLibelle) {
        this.eleves = eleves;
        this.classes = classes;
        this.statuts = statuts;
        this.pagination = pagination;
        this.q = q;
        this.classeId = classeId;
        this.statut = statut;
        this.page = page;
        this.totalPages = totalPages;
        this.totalElements = totalElements;
        this.totalInscrits = totalInscrits;
        this.anneeLibelle = anneeLibelle;
    }

    public List<EleveListeDto> getEleves() {
        return eleves;
    }

    public List<OptionClasseDto> getClasses() {
        return classes;
    }

    public List<OptionStatutDto> getStatuts() {
        return statuts;
    }

    public List<ElementPaginationDto> getPagination() {
        return pagination;
    }

    public String getQ() {
        return q;
    }

    public Long getClasseId() {
        return classeId;
    }

    public StatutInscription getStatut() {
        return statut;
    }

    public String getStatutCode() {
        return statut == null ? null : statut.name();
    }

    public int getPage() {
        return page;
    }

    public int getTotalPages() {
        return totalPages;
    }

    public long getTotalElements() {
        return totalElements;
    }

    public long getTotalInscrits() {
        return totalInscrits;
    }

    public String getAnneeLibelle() {
        return anneeLibelle;
    }

    public String getDebutFormate() {
        if (totalElements == 0) {
            return "0";
        }
        return formater(page * 10L + 1);
    }

    public String getFinFormate() {
        return formater(Math.min(totalElements, (page + 1) * 10L));
    }

    public String getTotalElementsFormate() {
        return formater(totalElements);
    }

    public String getTotalInscritsFormate() {
        return formater(totalInscrits);
    }

    private String formater(long valeur) {
        return String.valueOf(valeur).replaceAll("(\\d)(?=(\\d{3})+$)", "$1 ");
    }
}
