package com.gestionscolaire.dto;

public class LigneBulletinDto {

    private final Long matiereId;
    private final String matiere;
    private final String coefficient;
    private final String note;
    private final String moyenneClasse;
    private final String minimum;
    private final String maximum;
    private final String appreciation;
    private final boolean provisoire;

    public LigneBulletinDto(Long matiereId, String matiere, String coefficient, String note,
                            String moyenneClasse, String minimum, String maximum,
                            String appreciation, boolean provisoire) {
        this.matiereId = matiereId;
        this.matiere = matiere;
        this.coefficient = coefficient;
        this.note = note;
        this.moyenneClasse = moyenneClasse;
        this.minimum = minimum;
        this.maximum = maximum;
        this.appreciation = appreciation;
        this.provisoire = provisoire;
    }

    public Long getMatiereId() {
        return matiereId;
    }

    public String getMatiere() {
        return matiere;
    }

    public String getCoefficient() {
        return coefficient;
    }

    public String getNote() {
        return note;
    }

    public String getMoyenneClasse() {
        return moyenneClasse;
    }

    public String getMinimum() {
        return minimum;
    }

    public String getMaximum() {
        return maximum;
    }

    public String getMinMax() {
        if (minimum == null || maximum == null) {
            return "–";
        }
        return minimum + " – " + maximum;
    }

    public String getAppreciation() {
        return appreciation;
    }

    public boolean isProvisoire() {
        return provisoire;
    }
}
