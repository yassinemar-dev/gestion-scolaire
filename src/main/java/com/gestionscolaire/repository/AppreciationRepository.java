package com.gestionscolaire.repository;

import com.gestionscolaire.entity.Appreciation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AppreciationRepository extends JpaRepository<Appreciation, Long> {

    Optional<Appreciation> findByEleveIdAndMatiereIdAndAnneeScolaireIdAndSemestre(
            Long eleveId, Long matiereId, Long anneeScolaireId, int semestre);

    List<Appreciation> findByEleveIdAndAnneeScolaireIdAndSemestre(
            Long eleveId, Long anneeScolaireId, int semestre);
}
