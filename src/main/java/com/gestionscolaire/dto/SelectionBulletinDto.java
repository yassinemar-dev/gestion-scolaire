package com.gestionscolaire.dto;

public class SelectionBulletinDto {

    private final Long eleveId;
    private final String nom;
    private final String prenom;
    private final String codeMassar;
    private final String classeNom;

    public SelectionBulletinDto(Long eleveId, String nom, String prenom, String codeMassar, String classeNom) {
        this.eleveId = eleveId;
        this.nom = nom;
        this.prenom = prenom;
        this.codeMassar = codeMassar;
        this.classeNom = classeNom;
    }

    public Long getEleveId() {
        return eleveId;
    }

    public String getNom() {
        return nom;
    }

    public String getPrenom() {
        return prenom;
    }

    public String getNomComplet() {
        return prenom + " " + nom;
    }

    public String getCodeMassar() {
        return codeMassar;
    }

    public String getClasseNom() {
        return classeNom;
    }

    public String getInitiales() {
        return EleveListeDto.initiales(prenom, nom);
    }

    public String getCouleurAvatar() {
        return EleveListeDto.couleurAvatar(eleveId);
    }
}
