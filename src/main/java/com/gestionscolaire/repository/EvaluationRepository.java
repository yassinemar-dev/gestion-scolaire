package com.gestionscolaire.repository;

import com.gestionscolaire.entity.Evaluation;
import com.gestionscolaire.entity.StatutInscription;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface EvaluationRepository extends JpaRepository<Evaluation, Long> {

    List<Evaluation> findByEnseignementIdAndSemestreOrderByDateEvaluationAscIdAsc(Long enseignementId, int semestre);

    @Query("""
            select ev from Evaluation ev
            join fetch ev.enseignement en
            where en.classe.id = :classeId
              and ev.semestre = :semestre
            order by en.id asc, ev.dateEvaluation asc, ev.id asc
            """)
    List<Evaluation> trouverParClasseEtSemestre(@Param("classeId") Long classeId, @Param("semestre") int semestre);

    Optional<Evaluation> findByEnseignementIdAndLibelleAndSemestre(Long enseignementId, String libelle, int semestre);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Evaluation e where e.id = :id")
    Optional<Evaluation> verrouillerParId(@Param("id") Long id);

    @Query("""
            select ev.id, ev.libelle, ev.dateEvaluation, c.nom, m.nom,
                   count(distinct i.id) - count(distinct n.id)
            from Evaluation ev
            join ev.enseignement en
            join en.classe c
            join en.matiere m
            join Inscription i on i.classe = c and i.anneeScolaire.id = :anneeId
            left join Note n on n.evaluation = ev and n.inscription = i
            where c.anneeScolaire.id = :anneeId
              and ev.semestre = :semestre
              and ev.dateEvaluation <= :dateReference
              and i.statut <> :statutExclu
            group by ev.id, ev.libelle, ev.dateEvaluation, c.nom, m.nom
            having count(distinct i.id) > count(distinct n.id)
            order by ev.dateEvaluation desc, ev.id desc
            """)
    List<Object[]> trouverEvaluationsAvecNotesManquantes(@Param("anneeId") Long anneeId,
                                                         @Param("semestre") int semestre,
                                                         @Param("dateReference") LocalDate dateReference,
                                                         @Param("statutExclu") StatutInscription statutExclu);

    @Query("""
            select ev from Evaluation ev
            join fetch ev.enseignement en
            join fetch en.classe c
            join fetch en.matiere m
            where en.enseignant.id = :enseignantId
              and c.anneeScolaire.id = :anneeId
              and ev.semestre = :semestre
            order by ev.dateEvaluation asc, ev.id asc
            """)
    List<Evaluation> trouverPourEnseignantEtSemestre(@Param("anneeId") Long anneeId,
                                                     @Param("enseignantId") Long enseignantId,
                                                     @Param("semestre") int semestre);

    @Query("""
            select ev from Evaluation ev
            join fetch ev.enseignement en
            join fetch en.classe c
            join fetch en.matiere m
            where ev.semestre = :semestre
              and ev.dateEvaluation > :dateReference
              and c.anneeScolaire.id = :anneeId
              and exists (
                  select 1 from Inscription i
                  where i.eleve.id = :eleveId
                    and i.classe.id = c.id
                    and i.anneeScolaire.id = :anneeId
                    and i.statut <> :statutExclu
              )
            order by ev.dateEvaluation asc, ev.id asc
            """)
    List<Evaluation> trouverProchainsPourEleve(@Param("anneeId") Long anneeId,
                                               @Param("eleveId") Long eleveId,
                                               @Param("semestre") int semestre,
                                               @Param("dateReference") LocalDate dateReference,
                                               @Param("statutExclu") StatutInscription statutExclu,
                                               Pageable pageable);
}
