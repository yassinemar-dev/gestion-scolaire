package com.gestionscolaire.service;

import com.gestionscolaire.repository.AbsenceRepository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

/**
 * Compte les absences et les absences justifiées par élève sur une période.
 */
final class DashboardAbsences {

    private DashboardAbsences() {
    }

    static Map<Long, long[]> charger(AbsenceRepository absenceRepository,
                                     Collection<Long> eleveIds,
                                     LocalDate debut, LocalDate fin) {
        Map<Long, long[]> compteurs = new HashMap<>();
        if (eleveIds == null || eleveIds.isEmpty()) {
            return compteurs;
        }
        for (Object[] ligne : absenceRepository.compterParEleve(eleveIds, debut, fin)) {
            if (ligne == null || ligne.length < 3) {
                continue;
            }
            long eleveId = ((Number) ligne[0]).longValue();
            long total = ((Number) ligne[1]).longValue();
            long justifiees = ligne[2] == null ? 0L : ((Number) ligne[2]).longValue();
            compteurs.put(eleveId, new long[]{total, justifiees});
        }
        return compteurs;
    }
}
