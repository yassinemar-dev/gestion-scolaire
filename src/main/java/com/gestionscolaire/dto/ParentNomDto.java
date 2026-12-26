package com.gestionscolaire.dto;

public class ParentNomDto {

    private final Long eleveId;
    private final String nomComplet;

    public ParentNomDto(Long eleveId, String nomComplet) {
        this.eleveId = eleveId;
        this.nomComplet = nomComplet;
    }

    public Long getEleveId() {
        return eleveId;
    }

    public String getNomComplet() {
        return nomComplet;
    }
}
