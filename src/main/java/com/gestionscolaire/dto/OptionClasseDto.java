package com.gestionscolaire.dto;

public class OptionClasseDto {

    private final Long id;
    private final String nom;

    public OptionClasseDto(Long id, String nom) {
        this.id = id;
        this.nom = nom;
    }

    public Long getId() {
        return id;
    }

    public String getNom() {
        return nom;
    }
}
