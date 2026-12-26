package com.gestionscolaire.dto;

public class DerniereNoteDto {

    private final String matiere;
    private final String evaluation;
    private final String date;
    private final String note;
    private final String typeBadge;

    public DerniereNoteDto(String matiere, String evaluation, String date, String note, String typeBadge) {
        this.matiere = matiere;
        this.evaluation = evaluation;
        this.date = date;
        this.note = note;
        this.typeBadge = typeBadge;
    }

    public String getMatiere() {
        return matiere;
    }

    public String getEvaluation() {
        return evaluation;
    }

    public String getDate() {
        return date;
    }

    public String getNote() {
        return note;
    }

    public String getTypeBadge() {
        return typeBadge;
    }
}
