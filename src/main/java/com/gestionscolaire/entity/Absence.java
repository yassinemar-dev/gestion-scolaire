package com.gestionscolaire.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDate;

@Entity
@Table(name = "absence")
public class Absence {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "eleve_id", nullable = false)
    private Eleve eleve;

    @Column(name = "date_absence", nullable = false)
    private LocalDate dateAbsence;

    @Enumerated(EnumType.STRING)
    @Column(name = "demi_journee", nullable = false, length = 12)
    private DemiJournee demiJournee;

    @Column(nullable = false)
    private boolean justifiee;

    @Column(length = 255)
    private String motif;

    protected Absence() {
    }

    public Absence(Eleve eleve, LocalDate dateAbsence, DemiJournee demiJournee, boolean justifiee, String motif) {
        this.eleve = eleve;
        this.dateAbsence = dateAbsence;
        this.demiJournee = demiJournee;
        this.justifiee = justifiee;
        this.motif = motif;
    }

    public Long getId() {
        return id;
    }

    public Eleve getEleve() {
        return eleve;
    }

    public void setEleve(Eleve eleve) {
        this.eleve = eleve;
    }

    public LocalDate getDateAbsence() {
        return dateAbsence;
    }

    public void setDateAbsence(LocalDate dateAbsence) {
        this.dateAbsence = dateAbsence;
    }

    public DemiJournee getDemiJournee() {
        return demiJournee;
    }

    public void setDemiJournee(DemiJournee demiJournee) {
        this.demiJournee = demiJournee;
    }

    public boolean isJustifiee() {
        return justifiee;
    }

    public void setJustifiee(boolean justifiee) {
        this.justifiee = justifiee;
    }

    public String getMotif() {
        return motif;
    }

    public void setMotif(String motif) {
        this.motif = motif;
    }
}
