package com.gestionscolaire.dto;

public class OptionEleveDto {

    private final Long id;
    private final String libelle;

    public OptionEleveDto(Long id, String libelle) {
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
