package com.gestionscolaire.dto;

public class LigneNoteDto {

    private final Long inscriptionId;
    private final Long eleveId;
    private final String nom;
    private final String prenom;
    private final String codeMassar;
    private final String valeurSaisie;
    private final String erreur;

    public LigneNoteDto(Long inscriptionId, Long eleveId, String nom, String prenom,
                        String codeMassar, String valeurSaisie, String erreur) {
        this.inscriptionId = inscriptionId;
        this.eleveId = eleveId;
        this.nom = nom;
        this.prenom = prenom;
        this.codeMassar = codeMassar;
        this.valeurSaisie = valeurSaisie;
        this.erreur = erreur;
    }

    public Long getInscriptionId() {
        return inscriptionId;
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

    public String getCodeMassar() {
        return codeMassar;
    }

    public String getValeurSaisie() {
        return valeurSaisie;
    }

    public String getErreur() {
        return erreur;
    }

    public String getInitiales() {
        return EleveListeDto.initiales(prenom, nom);
    }

    public String getCouleurAvatar() {
        return EleveListeDto.couleurAvatar(eleveId);
    }
}
