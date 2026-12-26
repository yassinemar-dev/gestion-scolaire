package com.gestionscolaire.repository;

import com.gestionscolaire.entity.DecisionConseil;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface DecisionConseilRepository extends JpaRepository<DecisionConseil, Long> {

    Optional<DecisionConseil> findByEleveIdAndAnneeScolaireIdAndSemestre(
            Long eleveId, Long anneeScolaireId, int semestre);
}
