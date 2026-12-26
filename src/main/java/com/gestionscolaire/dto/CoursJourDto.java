package com.gestionscolaire.dto;

public class CoursJourDto {

    private final String horaire;
    private final String matiere;
    private final String salle;

    public CoursJourDto(String horaire, String matiere, String salle) {
        this.horaire = horaire;
        this.matiere = matiere;
        this.salle = salle;
    }

    public String getHoraire() {
        return horaire;
    }

    public String getMatiere() {
        return matiere;
    }

    public String getSalle() {
        return salle;
    }

    public String getDetails() {
        return matiere + " · " + salle;
    }
}
