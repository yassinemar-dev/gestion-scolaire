package com.gestionscolaire.repository;

import com.gestionscolaire.entity.Enseignement;
import com.gestionscolaire.entity.Matiere;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface EnseignementRepository extends JpaRepository<Enseignement, Long> {

    Optional<Enseignement> findByClasseIdAndMatiereId(Long classeId, Long matiereId);

    List<Enseignement> findByClasseIdOrderByMatiereOrdreAsc(Long classeId);

    List<Enseignement> findByEnseignantIdOrderByIdAsc(Long enseignantId);

    @Query("""
            select en from Enseignement en
            join fetch en.classe c
            join fetch en.matiere m
            join fetch en.enseignant t
            where c.anneeScolaire.id = :anneeId
              and (:enseignantId is null or t.id = :enseignantId)
            order by c.id asc, m.ordre asc
            """)
    List<Enseignement> trouverPourSaisie(@Param("anneeId") Long anneeId,
                                         @Param("enseignantId") Long enseignantId);

    @Query("""
            select en from Enseignement en
            join fetch en.matiere m
            where en.classe.id = :classeId
            order by m.ordre asc
            """)
    List<Enseignement> trouverParClassePourBulletin(@Param("classeId") Long classeId);

    @Query("""
            select distinct m from Enseignement en
            join en.matiere m
            where en.enseignant.id = :enseignantId
            order by m.ordre asc
            """)
    List<Matiere> trouverMatieresParEnseignantId(@Param("enseignantId") Long enseignantId);
}
