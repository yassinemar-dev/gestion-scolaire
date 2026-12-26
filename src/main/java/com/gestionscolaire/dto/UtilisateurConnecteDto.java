package com.gestionscolaire.dto;

public class UtilisateurConnecteDto {

    private final String initiales;
    private final String nomComplet;
    private final String libelleRole;
    private final String couleurAvatar;

    public UtilisateurConnecteDto(String initiales, String nomComplet, String libelleRole, String couleurAvatar) {
        this.initiales = initiales;
        this.nomComplet = nomComplet;
        this.libelleRole = libelleRole;
        this.couleurAvatar = couleurAvatar;
    }

    public String getInitiales() {
        return initiales;
    }

    public String getNomComplet() {
        return nomComplet;
    }

    public String getLibelleRole() {
        return libelleRole;
    }

    public String getCouleurAvatar() {
        return couleurAvatar;
    }
}
