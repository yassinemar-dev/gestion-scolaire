package com.gestionscolaire.repository;

import com.gestionscolaire.entity.Note;
import com.gestionscolaire.entity.StatutInscription;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface NoteRepository extends JpaRepository<Note, Long> {

    List<Note> findByEvaluationId(Long evaluationId);

    Optional<Note> findByEvaluationIdAndInscriptionId(Long evaluationId, Long inscriptionId);

    List<Note> findByInscriptionId(Long inscriptionId);

    boolean existsByInscriptionId(Long inscriptionId);

    @Query("""
            select n from Note n
            join fetch n.inscription i
            join fetch n.evaluation ev
            join fetch ev.enseignement en
            where n.evaluation.id = :evaluationId
            """)
    List<Note> trouverParEvaluation(@Param("evaluationId") Long evaluationId);

    @Query("""
            select n from Note n
            join fetch n.inscription i
            join fetch n.evaluation ev
            join fetch ev.enseignement en
            where i.classe.id = :classeId
              and i.anneeScolaire.id = :anneeId
              and i.statut <> :statutExclu
              and en.classe.id = :classeId
              and ev.semestre = :semestre
            """)
    List<Note> trouverPourBulletinClasse(@Param("classeId") Long classeId,
                                         @Param("anneeId") Long anneeId,
                                         @Param("semestre") int semestre,
                                         @Param("statutExclu") StatutInscription statutExclu);
}
