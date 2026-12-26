package com.gestionscolaire.dto;

public class OptionStatutDto {

    private final String valeur;
    private final String libelle;

    public OptionStatutDto(String valeur, String libelle) {
        this.valeur = valeur;
        this.libelle = libelle;
    }

    public String getValeur() {
        return valeur;
    }

    public String getLibelle() {
        return libelle;
    }
}
