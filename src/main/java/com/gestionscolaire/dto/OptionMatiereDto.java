package com.gestionscolaire.dto;

public class OptionMatiereDto {

    private final Long id;
    private final String nom;

    public OptionMatiereDto(Long id, String nom) {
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
