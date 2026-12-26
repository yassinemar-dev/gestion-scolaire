package com.gestionscolaire.dto;

import java.util.List;

public class InscriptionsPageDto {

    private final List<OptionEleveDto> eleves;
    private final List<OptionClasseDto> classes;
    private final List<OptionAnneeDto> annees;
    private final List<InscriptionRecenteDto> recentes;
    private final Long anneeId;
    private final Long eleveId;
    private final Long classeId;

    public InscriptionsPageDto(List<OptionEleveDto> eleves, List<OptionClasseDto> classes,
                               List<OptionAnneeDto> annees, List<InscriptionRecenteDto> recentes,
                               Long anneeId, Long eleveId, Long classeId) {
        this.eleves = eleves;
        this.classes = classes;
        this.annees = annees;
        this.recentes = recentes;
        this.anneeId = anneeId;
        this.eleveId = eleveId;
        this.classeId = classeId;
    }

    public List<OptionEleveDto> getEleves() {
        return eleves;
    }

    public List<OptionClasseDto> getClasses() {
        return classes;
    }

    public List<OptionAnneeDto> getAnnees() {
        return annees;
    }

    public List<InscriptionRecenteDto> getRecentes() {
        return recentes;
    }

    public Long getAnneeId() {
        return anneeId;
    }

    public Long getEleveId() {
        return eleveId;
    }

    public Long getClasseId() {
        return classeId;
    }
}
