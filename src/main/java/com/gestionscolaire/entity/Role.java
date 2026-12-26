package com.gestionscolaire.entity;

public enum Role {
    ADMIN("/admin"),
    ENSEIGNANT("/enseignant"),
    ELEVE("/eleve"),
    PARENT("/parent");

    private final String accueil;

    Role(String accueil) {
        this.accueil = accueil;
    }

    public String getAccueil() {
        return accueil;
    }
}
