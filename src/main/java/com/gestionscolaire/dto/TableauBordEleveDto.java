package com.gestionscolaire.dto;

import java.util.List;

public class TableauBordEleveDto {

    private final String sousTitre;
    private final String moyenneGenerale;
    private final String semestreLibelle;
    private final String rang;
    private final String evolutionRang;
    private final String tendanceRang;
    private final String absences;
    private final String absencesDetail;
    private final String prochainDevoirMatiere;
    private final String prochainDevoirDate;
    private final List<DerniereNoteDto> dernieresNotes;
    private final List<CoursJourDto> coursDuJour;

    public TableauBordEleveDto(String sousTitre,
                               String moyenneGenerale, String semestreLibelle,
                               String rang, String evolutionRang, String tendanceRang,
                               String absences, String absencesDetail,
                               String prochainDevoirMatiere, String prochainDevoirDate,
                               List<DerniereNoteDto> dernieresNotes,
                               List<CoursJourDto> coursDuJour) {
        this.sousTitre = sousTitre;
        this.moyenneGenerale = moyenneGenerale;
        this.semestreLibelle = semestreLibelle;
        this.rang = rang;
        this.evolutionRang = evolutionRang;
        this.tendanceRang = tendanceRang;
        this.absences = absences;
        this.absencesDetail = absencesDetail;
        this.prochainDevoirMatiere = prochainDevoirMatiere;
        this.prochainDevoirDate = prochainDevoirDate;
        this.dernieresNotes = dernieresNotes;
        this.coursDuJour = coursDuJour;
    }

    public String getSousTitre() {
        return sousTitre;
    }

    public String getMoyenneGenerale() {
        return moyenneGenerale;
    }

    public String getSemestreLibelle() {
        return semestreLibelle;
    }

    public String getRang() {
        return rang;
    }

    public String getEvolutionRang() {
        return evolutionRang;
    }

    public String getTendanceRang() {
        return tendanceRang;
    }

    public String getAbsences() {
        return absences;
    }

    public String getAbsencesDetail() {
        return absencesDetail;
    }

    public String getProchainDevoirMatiere() {
        return prochainDevoirMatiere;
    }

    public String getProchainDevoirDate() {
        return prochainDevoirDate;
    }

    public List<DerniereNoteDto> getDernieresNotes() {
        return dernieresNotes;
    }

    public List<CoursJourDto> getCoursDuJour() {
        return coursDuJour;
    }
}
