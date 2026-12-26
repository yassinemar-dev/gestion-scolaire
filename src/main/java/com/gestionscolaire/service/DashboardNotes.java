package com.gestionscolaire.service;

import com.gestionscolaire.dto.DerniereNoteDto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Met en forme les lignes de notes renvoyées par les requêtes des tableaux
 * de bord élève et parent (matière, évaluation, date, valeur).
 */
final class DashboardNotes {

    private static final DateTimeFormatter FORMAT_DATE_COURTE =
            DateTimeFormatter.ofPattern("d MMM", Locale.FRENCH);

    private DashboardNotes() {
    }

    static List<DerniereNoteDto> convertir(List<Object[]> lignes) {
        if (lignes == null || lignes.isEmpty()) {
            return List.of();
        }
        List<DerniereNoteDto> notes = new ArrayList<>();
        for (Object[] ligne : lignes) {
            if (ligne == null || ligne.length < 4) {
                continue;
            }
            String matiere = String.valueOf(ligne[0]);
            String evaluation = String.valueOf(ligne[1]);
            LocalDate date = (LocalDate) ligne[2];
            BigDecimal valeur = (BigDecimal) ligne[3];
            notes.add(new DerniereNoteDto(
                    matiere,
                    evaluation,
                    FORMAT_DATE_COURTE.format(date),
                    formaterNote(valeur),
                    typeBadge(valeur)
            ));
        }
        return List.copyOf(notes);
    }

    private static String formaterNote(BigDecimal valeur) {
        BigDecimal reduite = valeur.stripTrailingZeros();
        if (reduite.scale() < 0) {
            reduite = reduite.setScale(0);
        }
        return reduite.toPlainString().replace('.', ',');
    }

    private static String typeBadge(BigDecimal valeur) {
        if (valeur.compareTo(BigDecimal.valueOf(15)) >= 0) {
            return "succes";
        }
        if (valeur.compareTo(BigDecimal.TEN) >= 0) {
            return "attention";
        }
        return "danger";
    }
}
