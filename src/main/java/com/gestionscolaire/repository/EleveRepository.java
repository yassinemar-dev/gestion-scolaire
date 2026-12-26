package com.gestionscolaire.repository;

import com.gestionscolaire.entity.Eleve;
import com.gestionscolaire.entity.StatutInscription;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface EleveRepository extends JpaRepository<Eleve, Long> {

    Optional<Eleve> findByCodeMassarIgnoreCase(String codeMassar);

    Optional<Eleve> findByUtilisateurId(Long utilisateurId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Eleve e where e.id = :id")
    Optional<Eleve> verrouillerParId(@Param("id") Long id);

    @Query("""
            select e from Eleve e
            where not exists (
                select i.id from Inscription i
                where i.eleve = e
                  and i.anneeScolaire.id = :anneeId
                  and i.statut in :statutsExclus
            )
            order by e.nom asc, e.prenom asc, e.id asc
            """)
    List<Eleve> trouverInscriptibles(@Param("anneeId") Long anneeId,
                                     @Param("statutsExclus") Collection<StatutInscription> statutsExclus);
}
