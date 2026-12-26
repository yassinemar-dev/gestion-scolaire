package com.gestionscolaire.repository;

import com.gestionscolaire.entity.Absence;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

public interface AbsenceRepository extends JpaRepository<Absence, Long> {

    List<Absence> findByEleveIdAndDateAbsenceBetweenOrderByDateAbsenceDesc(Long eleveId, LocalDate debut, LocalDate fin);

    long countByEleveIdAndDateAbsenceBetween(Long eleveId, LocalDate debut, LocalDate fin);

    long countByDateAbsence(LocalDate date);

    @Query("""
            select a.eleve.id, count(a.id),
                   sum(case when a.justifiee = true then 1 else 0 end)
            from Absence a
            where a.eleve.id in :eleveIds
              and a.dateAbsence between :debut and :fin
            group by a.eleve.id
            """)
    List<Object[]> compterParEleve(@Param("eleveIds") Collection<Long> eleveIds,
                                   @Param("debut") LocalDate debut,
                                   @Param("fin") LocalDate fin);
}
