package com.gestionscolaire.repository;

import com.gestionscolaire.entity.Note;
import com.gestionscolaire.entity.StatutInscription;
import org.springframework.data.domain.Pageable;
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

    @Query("""
            select n.evaluation.id, n.inscription.id, n.valeur
            from Note n
            join n.inscription i
            where n.evaluation.enseignement.enseignant.id = :enseignantId
              and n.evaluation.enseignement.classe.anneeScolaire.id = :anneeId
              and n.evaluation.semestre = :semestre
              and i.statut <> :statutExclu
              and i.classe.id = n.evaluation.enseignement.classe.id
              and i.anneeScolaire.id = :anneeId
            order by n.evaluation.id asc, n.inscription.id asc
            """)
    List<Object[]> trouverNotesParEvaluationEtInscriptionEnseignant(@Param("anneeId") Long anneeId,
                                                                    @Param("enseignantId") Long enseignantId,
                                                                    @Param("semestre") int semestre,
                                                                    @Param("statutExclu") StatutInscription statutExclu);

    @Query("""
            select m.nom, ev.libelle, ev.dateEvaluation, n.valeur
            from Note n
            join n.evaluation ev
            join ev.enseignement en
            join en.matiere m
            join n.inscription i
            where i.eleve.id = :eleveId
              and i.anneeScolaire.id = :anneeId
              and i.statut <> :statutExclu
              and en.classe.id = i.classe.id
              and ev.semestre = :semestre
            order by ev.dateEvaluation desc, ev.id desc, n.id desc
            """)
    List<Object[]> trouverDernieresNotesEleve(@Param("eleveId") Long eleveId,
                                              @Param("anneeId") Long anneeId,
                                              @Param("semestre") int semestre,
                                              @Param("statutExclu") StatutInscription statutExclu,
                                              Pageable pageable);
}
