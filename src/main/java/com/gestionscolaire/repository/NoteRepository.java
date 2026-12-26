package com.gestionscolaire.repository;

import com.gestionscolaire.entity.Note;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface NoteRepository extends JpaRepository<Note, Long> {

    List<Note> findByEvaluationId(Long evaluationId);

    Optional<Note> findByEvaluationIdAndInscriptionId(Long evaluationId, Long inscriptionId);

    List<Note> findByInscriptionId(Long inscriptionId);

    boolean existsByInscriptionId(Long inscriptionId);
}
