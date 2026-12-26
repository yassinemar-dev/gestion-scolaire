package com.gestionscolaire.dto;

public class AlerteDashboardDto {

    private final String type;
    private final String libelle;
    private final String texte;

    public AlerteDashboardDto(String type, String libelle, String texte) {
        this.type = type;
        this.libelle = libelle;
        this.texte = texte;
    }

    public String getType() {
        return type;
    }

    public String getLibelle() {
        return libelle;
    }

    public String getTexte() {
        return texte;
    }
}
