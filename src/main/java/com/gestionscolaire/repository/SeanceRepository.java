package com.gestionscolaire.repository;

import com.gestionscolaire.entity.JourSemaine;
import com.gestionscolaire.entity.Seance;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface SeanceRepository extends JpaRepository<Seance, Long> {

    List<Seance> findByEnseignementClasseIdAndJourOrderByHeureDebutAsc(Long classeId, JourSemaine jour);

    List<Seance> findByEnseignementEnseignantIdAndJourOrderByHeureDebutAsc(Long enseignantId, JourSemaine jour);

    @Query("""
            select s from Seance s
            join fetch s.enseignement en
            join fetch en.classe c
            join fetch en.matiere m
            where en.enseignant.id = :enseignantId
              and c.anneeScolaire.id = :anneeId
              and s.jour = :jour
            order by s.heureDebut asc, s.id asc
            """)
    List<Seance> trouverPourEnseignantEtJour(@Param("anneeId") Long anneeId,
                                             @Param("enseignantId") Long enseignantId,
                                             @Param("jour") JourSemaine jour);
}
