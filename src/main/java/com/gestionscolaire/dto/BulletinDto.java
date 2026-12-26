package com.gestionscolaire.dto;

import java.util.List;

public class BulletinDto {

    private final Long eleveId;
    private final String nom;
    private final String prenom;
    private final String codeMassar;
    private final String classeNom;
    private final int effectif;
    private final String anneeLibelle;
    private final int semestre;
    private final List<LigneBulletinDto> matieres;
    private final String moyenneGenerale;
    private final String moyenneClasseGenerale;
    private final String rang;
    private final String absences;
    private final String decision;
    private final String typeBadgeDecision;
    private final boolean provisoire;
    private final String nomFichierPdf;

    public BulletinDto(Long eleveId, String nom, String prenom, String codeMassar,
                       String classeNom, int effectif, String anneeLibelle, int semestre,
                       List<LigneBulletinDto> matieres, String moyenneGenerale,
                       String moyenneClasseGenerale, String rang, String absences,
                       String decision, String typeBadgeDecision, boolean provisoire,
                       String nomFichierPdf) {
        this.eleveId = eleveId;
        this.nom = nom;
        this.prenom = prenom;
        this.codeMassar = codeMassar;
        this.classeNom = classeNom;
        this.effectif = effectif;
        this.anneeLibelle = anneeLibelle;
        this.semestre = semestre;
        this.matieres = matieres;
        this.moyenneGenerale = moyenneGenerale;
        this.moyenneClasseGenerale = moyenneClasseGenerale;
        this.rang = rang;
        this.absences = absences;
        this.decision = decision;
        this.typeBadgeDecision = typeBadgeDecision;
        this.provisoire = provisoire;
        this.nomFichierPdf = nomFichierPdf;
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

    public int getEffectif() {
        return effectif;
    }

    public String getClasseEffectif() {
        return classeNom + " (" + effectif + (effectif > 1 ? " élèves)" : " élève)");
    }

    public String getAnneeLibelle() {
        return anneeLibelle;
    }

    public int getSemestre() {
        return semestre;
    }

    public String getSemestreLibelle() {
        return "Semestre " + semestre;
    }

    public String getPeriodeLibelle() {
        return getSemestreLibelle() + " · " + anneeLibelle;
    }

    public List<LigneBulletinDto> getMatieres() {
        return matieres;
    }

    public String getMoyenneGenerale() {
        return moyenneGenerale;
    }

    public String getMoyenneClasseGenerale() {
        return moyenneClasseGenerale;
    }

    public String getRang() {
        return rang;
    }

    public String getAbsences() {
        return absences;
    }

    public String getDecision() {
        return decision;
    }

    public String getTypeBadgeDecision() {
        return typeBadgeDecision;
    }

    public boolean isProvisoire() {
        return provisoire;
    }

    public boolean isAvecMoyenne() {
        return !"–".equals(moyenneGenerale);
    }

    public String getNomFichierPdf() {
        return nomFichierPdf;
    }
}
