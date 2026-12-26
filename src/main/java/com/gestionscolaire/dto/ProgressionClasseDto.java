package com.gestionscolaire.dto;

public class ProgressionClasseDto {

    private final Long classeId;
    private final String classeNom;
    private final Long matiereId;
    private final String matiereNom;
    private final Long evaluationId;
    private final int notes;
    private final int total;
    private final int pourcentage;
    private final String styleBarre;

    public ProgressionClasseDto(Long classeId, String classeNom, Long matiereId, String matiereNom,
                                Long evaluationId, int notes, int total, int pourcentage, String styleBarre) {
        this.classeId = classeId;
        this.classeNom = classeNom;
        this.matiereId = matiereId;
        this.matiereNom = matiereNom;
        this.evaluationId = evaluationId;
        this.notes = notes;
        this.total = total;
        this.pourcentage = pourcentage;
        this.styleBarre = styleBarre;
    }

    public Long getClasseId() {
        return classeId;
    }

    public String getClasseNom() {
        return classeNom;
    }

    public Long getMatiereId() {
        return matiereId;
    }

    public String getMatiereNom() {
        return matiereNom;
    }

    public Long getEvaluationId() {
        return evaluationId;
    }

    public int getNotes() {
        return notes;
    }

    public int getTotal() {
        return total;
    }

    public int getPourcentage() {
        return pourcentage;
    }

    public String getStyleBarre() {
        return styleBarre;
    }

    public String getProgressionTexte() {
        return notes + "/" + total;
    }
}
