package com.gestionscolaire.dto;

import com.gestionscolaire.entity.StatutInscription;

import java.util.Locale;

public class EleveListeDto {

    private static final String[] COULEURS_AVATAR = {
            "vert", "sarcelle", "bleu", "sarcelle", "bleu",
            "sarcelle", "violet", "sarcelle", "vert", "sarcelle"
    };

    private Long id;
    private String nom;
    private String prenom;
    private String codeMassar;
    private String classe;
    private String parentNomComplet;
    private StatutInscription statut;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public String getPrenom() {
        return prenom;
    }

    public void setPrenom(String prenom) {
        this.prenom = prenom;
    }

    public String getCodeMassar() {
        return codeMassar;
    }

    public void setCodeMassar(String codeMassar) {
        this.codeMassar = codeMassar;
    }

    public String getClasse() {
        return classe;
    }

    public void setClasse(String classe) {
        this.classe = classe;
    }

    public String getParentNomComplet() {
        return parentNomComplet;
    }

    public void setParentNomComplet(String parentNomComplet) {
        this.parentNomComplet = parentNomComplet;
    }

    public StatutInscription getStatut() {
        return statut;
    }

    public void setStatut(StatutInscription statut) {
        this.statut = statut;
    }

    public String getInitiales() {
        return initiales(prenom, nom);
    }

    public String getCouleurAvatar() {
        return couleurAvatar(id);
    }

    public static String initiales(String prenom, String nom) {
        return (premiereLettre(prenom) + premiereLettre(nom)).toUpperCase(Locale.ROOT);
    }

    public static String couleurAvatar(Long id) {
        int index = id == null ? 0 : (int) Math.floorMod(id - 1, COULEURS_AVATAR.length);
        return COULEURS_AVATAR[index];
    }

    public String getLibelleStatut() {
        return switch (statut) {
            case VALIDEE -> "Inscrit";
            case EN_ATTENTE -> "En attente";
            case INCOMPLET -> "Dossier incomplet";
            case TRANSFERE -> "Transféré";
        };
    }

    public String getTypeBadge() {
        return switch (statut) {
            case VALIDEE -> "succes";
            case EN_ATTENTE -> "attention";
            case INCOMPLET -> "danger";
            case TRANSFERE -> "neutre";
        };
    }

    private static String premiereLettre(String texte) {
        if (texte == null || texte.isBlank()) {
            return "";
        }
        return texte.trim().substring(0, 1);
    }
}
