package com.gestionscolaire.dto;

public class EffectifNiveauDto {

    private final String niveau;
    private final long effectif;
    private final String effectifFormate;
    private final int hauteurPourcent;
    private final boolean accentue;

    public EffectifNiveauDto(String niveau, long effectif, String effectifFormate,
                             int hauteurPourcent, boolean accentue) {
        this.niveau = niveau;
        this.effectif = effectif;
        this.effectifFormate = effectifFormate;
        this.hauteurPourcent = hauteurPourcent;
        this.accentue = accentue;
    }

    public String getNiveau() {
        return niveau;
    }

    public long getEffectif() {
        return effectif;
    }

    public String getEffectifFormate() {
        return effectifFormate;
    }

    public int getHauteurPourcent() {
        return hauteurPourcent;
    }

    public boolean isAccentue() {
        return accentue;
    }
}
