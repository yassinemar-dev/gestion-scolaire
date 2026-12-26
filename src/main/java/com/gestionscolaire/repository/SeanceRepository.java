package com.gestionscolaire.repository;

import com.gestionscolaire.entity.JourSemaine;
import com.gestionscolaire.entity.Seance;
import com.gestionscolaire.entity.StatutInscription;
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

    @Query("""
            select s from Seance s
            join fetch s.enseignement en
            join fetch en.classe c
            join fetch en.matiere m
            where s.jour = :jour
              and c.anneeScolaire.id = :anneeId
              and exists (
                  select 1 from Inscription i
                  where i.eleve.id = :eleveId
                    and i.classe.id = c.id
                    and i.anneeScolaire.id = :anneeId
                    and i.statut <> :statutExclu
              )
            order by s.heureDebut asc, s.id asc
            """)
    List<Seance> trouverPourEleveEtJour(@Param("anneeId") Long anneeId,
                                        @Param("eleveId") Long eleveId,
                                        @Param("jour") JourSemaine jour,
                                        @Param("statutExclu") StatutInscription statutExclu);
}
