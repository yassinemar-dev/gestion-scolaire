package com.gestionscolaire.repository;

import com.gestionscolaire.entity.Appreciation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface AppreciationRepository extends JpaRepository<Appreciation, Long> {

    Optional<Appreciation> findByEleveIdAndMatiereIdAndAnneeScolaireIdAndSemestre(
            Long eleveId, Long matiereId, Long anneeScolaireId, int semestre);

    List<Appreciation> findByEleveIdAndAnneeScolaireIdAndSemestre(
            Long eleveId, Long anneeScolaireId, int semestre);

    @Query("""
            select a from Appreciation a
            join fetch a.matiere m
            where a.eleve.id = :eleveId
              and a.anneeScolaire.id = :anneeId
              and a.semestre = :semestre
            """)
    List<Appreciation> trouverPourBulletin(@Param("eleveId") Long eleveId,
                                           @Param("anneeId") Long anneeId,
                                           @Param("semestre") int semestre);
}
