package com.gestionscolaire.repository;

import com.gestionscolaire.entity.Absence;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface AbsenceRepository extends JpaRepository<Absence, Long> {

    List<Absence> findByEleveIdAndDateAbsenceBetweenOrderByDateAbsenceDesc(Long eleveId, LocalDate debut, LocalDate fin);

    long countByEleveIdAndDateAbsenceBetween(Long eleveId, LocalDate debut, LocalDate fin);

    long countByDateAbsence(LocalDate date);
}
