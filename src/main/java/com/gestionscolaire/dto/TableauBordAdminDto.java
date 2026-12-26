package com.gestionscolaire.dto;

import java.util.List;

public class TableauBordAdminDto {

    private final String sousTitre;
    private final String anneeLibelle;
    private final long elevesInscrits;
    private final String elevesInscritsFormate;
    private final String comparaisonEleves;
    private final String tendanceEleves;
    private final long enseignants;
    private final String enseignantsFormate;
    private final String sousTitreEnseignants;
    private final long classes;
    private final String classesFormate;
    private final String sousTitreClasses;
    private final long absencesAujourdhui;
    private final String absencesFormate;
    private final String pourcentageAbsences;
    private final List<EffectifNiveauDto> effectifsNiveaux;
    private final List<AlerteDashboardDto> alertes;
    private final List<InscriptionRecenteDto> dernieresInscriptions;

    public TableauBordAdminDto(String sousTitre, String anneeLibelle,
                               long elevesInscrits, String elevesInscritsFormate,
                               String comparaisonEleves, String tendanceEleves,
                               long enseignants, String enseignantsFormate, String sousTitreEnseignants,
                               long classes, String classesFormate, String sousTitreClasses,
                               long absencesAujourdhui, String absencesFormate, String pourcentageAbsences,
                               List<EffectifNiveauDto> effectifsNiveaux,
                               List<AlerteDashboardDto> alertes,
                               List<InscriptionRecenteDto> dernieresInscriptions) {
        this.sousTitre = sousTitre;
        this.anneeLibelle = anneeLibelle;
        this.elevesInscrits = elevesInscrits;
        this.elevesInscritsFormate = elevesInscritsFormate;
        this.comparaisonEleves = comparaisonEleves;
        this.tendanceEleves = tendanceEleves;
        this.enseignants = enseignants;
        this.enseignantsFormate = enseignantsFormate;
        this.sousTitreEnseignants = sousTitreEnseignants;
        this.classes = classes;
        this.classesFormate = classesFormate;
        this.sousTitreClasses = sousTitreClasses;
        this.absencesAujourdhui = absencesAujourdhui;
        this.absencesFormate = absencesFormate;
        this.pourcentageAbsences = pourcentageAbsences;
        this.effectifsNiveaux = effectifsNiveaux;
        this.alertes = alertes;
        this.dernieresInscriptions = dernieresInscriptions;
    }

    public String getSousTitre() {
        return sousTitre;
    }

    public String getAnneeLibelle() {
        return anneeLibelle;
    }

    public long getElevesInscrits() {
        return elevesInscrits;
    }

    public String getElevesInscritsFormate() {
        return elevesInscritsFormate;
    }

    public String getComparaisonEleves() {
        return comparaisonEleves;
    }

    public String getTendanceEleves() {
        return tendanceEleves;
    }

    public long getEnseignants() {
        return enseignants;
    }

    public String getEnseignantsFormate() {
        return enseignantsFormate;
    }

    public String getSousTitreEnseignants() {
        return sousTitreEnseignants;
    }

    public long getClasses() {
        return classes;
    }

    public String getClassesFormate() {
        return classesFormate;
    }

    public String getSousTitreClasses() {
        return sousTitreClasses;
    }

    public long getAbsencesAujourdhui() {
        return absencesAujourdhui;
    }

    public String getAbsencesFormate() {
        return absencesFormate;
    }

    public String getPourcentageAbsences() {
        return pourcentageAbsences;
    }

    public List<EffectifNiveauDto> getEffectifsNiveaux() {
        return effectifsNiveaux;
    }

    public List<AlerteDashboardDto> getAlertes() {
        return alertes;
    }

    public List<InscriptionRecenteDto> getDernieresInscriptions() {
        return dernieresInscriptions;
    }
}
