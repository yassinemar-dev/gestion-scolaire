package com.gestionscolaire.dto;

import java.util.List;

public class TableauBordEnseignantDto {

    private final String sousTitre;
    private final long mesClasses;
    private final String mesClassesFormate;
    private final String listeClasses;
    private final long elevesSuivis;
    private final String elevesSuivisFormate;
    private final long evaluationsASaisir;
    private final String evaluationsASaisirFormate;
    private final String sousTitreEvaluations;
    private final String typeSousTitreEvaluations;
    private final String moyenneGenerale;
    private final String comparaisonMoyenne;
    private final String tendanceMoyenne;
    private final String nombreSeances;
    private final List<SeanceJourDto> seances;
    private final String titreProgression;
    private final String urlSaisir;
    private final List<ProgressionClasseDto> progressions;

    public TableauBordEnseignantDto(String sousTitre,
                                    long mesClasses, String mesClassesFormate, String listeClasses,
                                    long elevesSuivis, String elevesSuivisFormate,
                                    long evaluationsASaisir, String evaluationsASaisirFormate,
                                    String sousTitreEvaluations, String typeSousTitreEvaluations,
                                    String moyenneGenerale, String comparaisonMoyenne, String tendanceMoyenne,
                                    String nombreSeances, List<SeanceJourDto> seances,
                                    String titreProgression, String urlSaisir,
                                    List<ProgressionClasseDto> progressions) {
        this.sousTitre = sousTitre;
        this.mesClasses = mesClasses;
        this.mesClassesFormate = mesClassesFormate;
        this.listeClasses = listeClasses;
        this.elevesSuivis = elevesSuivis;
        this.elevesSuivisFormate = elevesSuivisFormate;
        this.evaluationsASaisir = evaluationsASaisir;
        this.evaluationsASaisirFormate = evaluationsASaisirFormate;
        this.sousTitreEvaluations = sousTitreEvaluations;
        this.typeSousTitreEvaluations = typeSousTitreEvaluations;
        this.moyenneGenerale = moyenneGenerale;
        this.comparaisonMoyenne = comparaisonMoyenne;
        this.tendanceMoyenne = tendanceMoyenne;
        this.nombreSeances = nombreSeances;
        this.seances = seances;
        this.titreProgression = titreProgression;
        this.urlSaisir = urlSaisir;
        this.progressions = progressions;
    }

    public String getSousTitre() {
        return sousTitre;
    }

    public long getMesClasses() {
        return mesClasses;
    }

    public String getMesClassesFormate() {
        return mesClassesFormate;
    }

    public String getListeClasses() {
        return listeClasses;
    }

    public long getElevesSuivis() {
        return elevesSuivis;
    }

    public String getElevesSuivisFormate() {
        return elevesSuivisFormate;
    }

    public long getEvaluationsASaisir() {
        return evaluationsASaisir;
    }

    public String getEvaluationsASaisirFormate() {
        return evaluationsASaisirFormate;
    }

    public String getSousTitreEvaluations() {
        return sousTitreEvaluations;
    }

    public String getTypeSousTitreEvaluations() {
        return typeSousTitreEvaluations;
    }

    public String getMoyenneGenerale() {
        return moyenneGenerale;
    }

    public String getComparaisonMoyenne() {
        return comparaisonMoyenne;
    }

    public String getTendanceMoyenne() {
        return tendanceMoyenne;
    }

    public String getNombreSeances() {
        return nombreSeances;
    }

    public List<SeanceJourDto> getSeances() {
        return seances;
    }

    public String getTitreProgression() {
        return titreProgression;
    }

    public String getUrlSaisir() {
        return urlSaisir;
    }

    public List<ProgressionClasseDto> getProgressions() {
        return progressions;
    }
}
