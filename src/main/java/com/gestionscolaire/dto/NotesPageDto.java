package com.gestionscolaire.dto;

import java.util.List;

public class NotesPageDto {

    private final List<OptionClasseDto> classes;
    private final List<OptionMatiereDto> matieres;
    private final List<OptionEvaluationDto> evaluations;
    private final Long classeId;
    private final Long matiereId;
    private final Long evaluationId;
    private final String classeNom;
    private final String matiereNom;
    private final String evaluationLibelle;
    private final String coefficient;
    private final List<LigneNoteDto> lignes;
    private final int notesSaisies;
    private final int totalEleves;
    private final String moyenneProvisoire;
    private final boolean contientErreurs;
    private final boolean enregistrementEffectue;

    public NotesPageDto(List<OptionClasseDto> classes, List<OptionMatiereDto> matieres,
                        List<OptionEvaluationDto> evaluations, Long classeId, Long matiereId,
                        Long evaluationId, String classeNom, String matiereNom,
                        String evaluationLibelle, String coefficient, List<LigneNoteDto> lignes,
                        int notesSaisies, int totalEleves, String moyenneProvisoire,
                        boolean contientErreurs, boolean enregistrementEffectue) {
        this.classes = classes;
        this.matieres = matieres;
        this.evaluations = evaluations;
        this.classeId = classeId;
        this.matiereId = matiereId;
        this.evaluationId = evaluationId;
        this.classeNom = classeNom;
        this.matiereNom = matiereNom;
        this.evaluationLibelle = evaluationLibelle;
        this.coefficient = coefficient;
        this.lignes = lignes;
        this.notesSaisies = notesSaisies;
        this.totalEleves = totalEleves;
        this.moyenneProvisoire = moyenneProvisoire;
        this.contientErreurs = contientErreurs;
        this.enregistrementEffectue = enregistrementEffectue;
    }

    public List<OptionClasseDto> getClasses() {
        return classes;
    }

    public List<OptionMatiereDto> getMatieres() {
        return matieres;
    }

    public List<OptionEvaluationDto> getEvaluations() {
        return evaluations;
    }

    public Long getClasseId() {
        return classeId;
    }

    public Long getMatiereId() {
        return matiereId;
    }

    public Long getEvaluationId() {
        return evaluationId;
    }

    public String getClasseNom() {
        return classeNom;
    }

    public String getMatiereNom() {
        return matiereNom;
    }

    public String getEvaluationLibelle() {
        return evaluationLibelle;
    }

    public String getCoefficient() {
        return coefficient;
    }

    public List<LigneNoteDto> getLignes() {
        return lignes;
    }

    public int getNotesSaisies() {
        return notesSaisies;
    }

    public int getTotalEleves() {
        return totalEleves;
    }

    public String getMoyenneProvisoire() {
        return moyenneProvisoire;
    }

    public boolean isContientErreurs() {
        return contientErreurs;
    }

    public boolean isEnregistrementEffectue() {
        return enregistrementEffectue;
    }

    public String getLibelleNotes() {
        return notesSaisies > 1 ? "notes saisies" : "note saisie";
    }

    public String getTexteCompteur() {
        String moyenne = moyenneProvisoire == null ? "–" : moyenneProvisoire;
        return notesSaisies + " " + getLibelleNotes() + " sur " + totalEleves
                + " · moyenne provisoire " + moyenne;
    }
}
