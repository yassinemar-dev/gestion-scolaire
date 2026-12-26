package com.gestionscolaire.repository;

import com.gestionscolaire.entity.Enseignement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EnseignementRepository extends JpaRepository<Enseignement, Long> {

    Optional<Enseignement> findByClasseIdAndMatiereId(Long classeId, Long matiereId);

    List<Enseignement> findByClasseIdOrderByMatiereOrdreAsc(Long classeId);

    List<Enseignement> findByEnseignantIdOrderByIdAsc(Long enseignantId);
}
