package com.gestionscolaire.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class EleveFormulaireDto {

    private Long id;

    @NotBlank(message = "Le nom est obligatoire.")
    @Size(max = 100, message = "Le nom ne doit pas dépasser 100 caractères.")
    private String nom;

    @NotBlank(message = "Le prénom est obligatoire.")
    @Size(max = 100, message = "Le prénom ne doit pas dépasser 100 caractères.")
    private String prenom;

    @NotBlank(message = "La date de naissance est obligatoire.")
    @Pattern(regexp = "^\\d{2}/\\d{2}/\\d{4}$", message = "La date de naissance doit être au format jj/mm/aaaa.")
    private String dateNaissance;

    @NotBlank(message = "Le code Massar est obligatoire.")
    @Pattern(regexp = "^[A-Za-z][0-9]{9}$", message = "Le code Massar doit contenir une lettre suivie de 9 chiffres.")
    private String codeMassar;

    @NotBlank(message = "Le sexe est obligatoire.")
    @Pattern(regexp = "MASCULIN|FEMININ", message = "Le sexe sélectionné est invalide.")
    private String sexe;

    @NotBlank(message = "Le niveau est obligatoire.")
    @Pattern(regexp = "1AC|2AC|3AC|TC|1BAC|2BAC", message = "Le niveau sélectionné est invalide.")
    private String niveau;

    @NotNull(message = "La classe est obligatoire.")
    private Long classeId;

    @NotBlank(message = "Le nom complet du parent est obligatoire.")
    @Size(max = 150, message = "Le nom complet du parent ne doit pas dépasser 150 caractères.")
    private String parentNomComplet;

    @NotBlank(message = "L'adresse e-mail du parent est obligatoire.")
    @Email(message = "L'adresse e-mail du parent n'est pas valide.")
    @Size(max = 255, message = "L'adresse e-mail du parent ne doit pas dépasser 255 caractères.")
    private String parentEmail;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public String getPrenom() {
        return prenom;
    }

    public void setPrenom(String prenom) {
        this.prenom = prenom;
    }

    public String getDateNaissance() {
        return dateNaissance;
    }

    public void setDateNaissance(String dateNaissance) {
        this.dateNaissance = dateNaissance;
    }

    public String getCodeMassar() {
        return codeMassar;
    }

    public void setCodeMassar(String codeMassar) {
        this.codeMassar = codeMassar;
    }

    public String getSexe() {
        return sexe;
    }

    public void setSexe(String sexe) {
        this.sexe = sexe;
    }

    public String getNiveau() {
        return niveau;
    }

    public void setNiveau(String niveau) {
        this.niveau = niveau;
    }

    public Long getClasseId() {
        return classeId;
    }

    public void setClasseId(Long classeId) {
        this.classeId = classeId;
    }

    public String getParentNomComplet() {
        return parentNomComplet;
    }

    public void setParentNomComplet(String parentNomComplet) {
        this.parentNomComplet = parentNomComplet;
    }

    public String getParentEmail() {
        return parentEmail;
    }

    public void setParentEmail(String parentEmail) {
        this.parentEmail = parentEmail;
    }
}
