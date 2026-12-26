package com.gestionscolaire.dto;

import com.gestionscolaire.entity.StatutInscription;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class InscriptionRecenteDto {

    private static final DateTimeFormatter FORMAT_DATE =
            DateTimeFormatter.ofPattern("d MMM yyyy", Locale.FRENCH);

    private final Long eleveId;
    private final String nom;
    private final String prenom;
    private final String codeMassar;
    private final String classe;
    private final String anneeLibelle;
    private final LocalDate dateInscription;
    private final StatutInscription statut;

    public InscriptionRecenteDto(Long eleveId, String nom, String prenom, String codeMassar,
                                 String classe, String anneeLibelle, LocalDate dateInscription,
                                 StatutInscription statut) {
        this.eleveId = eleveId;
        this.nom = nom;
        this.prenom = prenom;
        this.codeMassar = codeMassar;
        this.classe = classe;
        this.anneeLibelle = anneeLibelle;
        this.dateInscription = dateInscription;
        this.statut = statut;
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

    public String getCodeMassar() {
        return codeMassar;
    }

    public String getClasse() {
        return classe;
    }

    public String getAnneeLibelle() {
        return anneeLibelle;
    }

    public LocalDate getDateInscription() {
        return dateInscription;
    }

    public StatutInscription getStatut() {
        return statut;
    }

    public String getInitiales() {
        return EleveListeDto.initiales(prenom, nom);
    }

    public String getCouleurAvatar() {
        return EleveListeDto.couleurAvatar(eleveId);
    }

    public String getDateFormatee() {
        return FORMAT_DATE.format(dateInscription);
    }

    public String getLibelleStatut() {
        return switch (statut) {
            case VALIDEE -> "Validée";
            case EN_ATTENTE -> "En attente";
            case INCOMPLET -> "Incomplet";
            case TRANSFERE -> "Transféré";
        };
    }

    public String getLibelleStatutDashboard() {
        return statut == StatutInscription.INCOMPLET ? "Dossier incomplet" : getLibelleStatut();
    }

    public String getTypeBadge() {
        return switch (statut) {
            case VALIDEE -> "succes";
            case EN_ATTENTE -> "attention";
            case INCOMPLET -> "danger";
            case TRANSFERE -> "neutre";
        };
    }
}
