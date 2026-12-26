package com.gestionscolaire.dto;

public class OptionEvaluationDto {

    private final Long id;
    private final String libelle;

    public OptionEvaluationDto(Long id, String libelle) {
        this.id = id;
        this.libelle = libelle;
    }

    public Long getId() {
        return id;
    }

    public String getLibelle() {
        return libelle;
    }
}
