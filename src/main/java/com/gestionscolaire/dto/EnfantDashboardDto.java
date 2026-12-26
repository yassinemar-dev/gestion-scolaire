package com.gestionscolaire.dto;

public class EnfantDashboardDto {

    private final Long eleveId;
    private final String nom;
    private final String prenom;
    private final String initiales;
    private final String couleurAvatar;
    private final String classeNom;
    private final String niveauLibelle;
    private final String moyenneGenerale;
    private final String rang;
    private final long absencesTotal;
    private final long absencesJustifiees;
    private final long absencesNonJustifiees;

    public EnfantDashboardDto(Long eleveId, String nom, String prenom,
                              String initiales, String couleurAvatar,
                              String classeNom, String niveauLibelle,
                              String moyenneGenerale, String rang,
                              long absencesTotal, long absencesJustifiees, long absencesNonJustifiees) {
        this.eleveId = eleveId;
        this.nom = nom;
        this.prenom = prenom;
        this.initiales = initiales;
        this.couleurAvatar = couleurAvatar;
        this.classeNom = classeNom;
        this.niveauLibelle = niveauLibelle;
        this.moyenneGenerale = moyenneGenerale;
        this.rang = rang;
        this.absencesTotal = absencesTotal;
        this.absencesJustifiees = absencesJustifiees;
        this.absencesNonJustifiees = absencesNonJustifiees;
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

    public String getInitiales() {
        return initiales;
    }

    public String getCouleurAvatar() {
        return couleurAvatar;
    }

    public String getClasseNom() {
        return classeNom;
    }

    public String getNiveauLibelle() {
        return niveauLibelle;
    }

    public String getMoyenneGenerale() {
        return moyenneGenerale;
    }

    public String getRang() {
        return rang;
    }

    public String getRangParent() {
        if (rang == null || rang.startsWith("–")) {
            return null;
        }
        return "Rang " + rang.replace(" / ", " sur ");
    }

    public long getAbsencesTotal() {
        return absencesTotal;
    }

    public long getAbsencesJustifiees() {
        return absencesJustifiees;
    }

    public long getAbsencesNonJustifiees() {
        return absencesNonJustifiees;
    }

    public String getLibelleAbsenceNonJustifiee() {
        if (absencesNonJustifiees <= 0) {
            return null;
        }
        return absencesNonJustifiees + (absencesNonJustifiees > 1
                ? " absences non justifiées"
                : " absence non justifiée");
    }

    public String getUrlBulletin() {
        return "/parent/bulletins/" + eleveId;
    }
}
