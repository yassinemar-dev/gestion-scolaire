package com.gestionscolaire.repository;

import com.gestionscolaire.entity.Evaluation;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface EvaluationRepository extends JpaRepository<Evaluation, Long> {

    List<Evaluation> findByEnseignementIdAndSemestreOrderByDateEvaluationAscIdAsc(Long enseignementId, int semestre);

    Optional<Evaluation> findByEnseignementIdAndLibelleAndSemestre(Long enseignementId, String libelle, int semestre);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Evaluation e where e.id = :id")
    Optional<Evaluation> verrouillerParId(@Param("id") Long id);
}
