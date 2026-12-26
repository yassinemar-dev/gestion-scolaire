package com.gestionscolaire.repository;

import com.gestionscolaire.entity.Inscription;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface InscriptionRepository extends JpaRepository<Inscription, Long> {

    Optional<Inscription> findByEleveIdAndAnneeScolaireId(Long eleveId, Long anneeScolaireId);

    List<Inscription> findByClasseIdAndAnneeScolaireIdOrderByIdAsc(Long classeId, Long anneeScolaireId);

    List<Inscription> findByAnneeScolaireId(Long anneeScolaireId);
}
