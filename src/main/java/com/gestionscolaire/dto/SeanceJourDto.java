package com.gestionscolaire.dto;

public class SeanceJourDto {

    private final Long seanceId;
    private final String horaire;
    private final String classe;
    private final String salle;

    public SeanceJourDto(Long seanceId, String horaire, String classe, String salle) {
        this.seanceId = seanceId;
        this.horaire = horaire;
        this.classe = classe;
        this.salle = salle;
    }

    public Long getSeanceId() {
        return seanceId;
    }

    public String getHoraire() {
        return horaire;
    }

    public String getClasse() {
        return classe;
    }

    public String getSalle() {
        return salle;
    }
}
