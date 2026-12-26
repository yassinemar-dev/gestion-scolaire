package com.gestionscolaire.repository;

import com.gestionscolaire.entity.Evaluation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EvaluationRepository extends JpaRepository<Evaluation, Long> {

    List<Evaluation> findByEnseignementIdAndSemestreOrderByDateEvaluationAscIdAsc(Long enseignementId, int semestre);

    Optional<Evaluation> findByEnseignementIdAndLibelleAndSemestre(Long enseignementId, String libelle, int semestre);
}
