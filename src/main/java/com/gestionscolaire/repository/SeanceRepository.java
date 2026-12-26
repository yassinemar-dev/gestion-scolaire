package com.gestionscolaire.repository;

import com.gestionscolaire.entity.JourSemaine;
import com.gestionscolaire.entity.Seance;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SeanceRepository extends JpaRepository<Seance, Long> {

    List<Seance> findByEnseignementClasseIdAndJourOrderByHeureDebutAsc(Long classeId, JourSemaine jour);

    List<Seance> findByEnseignementEnseignantIdAndJourOrderByHeureDebutAsc(Long enseignantId, JourSemaine jour);
}
