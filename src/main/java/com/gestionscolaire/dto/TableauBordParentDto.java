package com.gestionscolaire.dto;

import java.util.List;

public class TableauBordParentDto {

    private final String sousTitre;
    private final List<EnfantDashboardDto> enfants;
    private final String prenomEnfant;
    private final String urlBulletin;
    private final List<DerniereNoteDto> dernieresNotes;

    public TableauBordParentDto(String sousTitre,
                                List<EnfantDashboardDto> enfants,
                                String prenomEnfant,
                                String urlBulletin,
                                List<DerniereNoteDto> dernieresNotes) {
        this.sousTitre = sousTitre;
        this.enfants = enfants;
        this.prenomEnfant = prenomEnfant;
        this.urlBulletin = urlBulletin;
        this.dernieresNotes = dernieresNotes;
    }

    public String getSousTitre() {
        return sousTitre;
    }

    public List<EnfantDashboardDto> getEnfants() {
        return enfants;
    }

    public String getPrenomEnfant() {
        return prenomEnfant;
    }

    public String getTitreDernieresNotes() {
        return prenomEnfant == null ? "Dernières notes" : "Dernières notes de " + prenomEnfant;
    }

    public String getUrlBulletin() {
        return urlBulletin;
    }

    public List<DerniereNoteDto> getDernieresNotes() {
        return dernieresNotes;
    }
}
