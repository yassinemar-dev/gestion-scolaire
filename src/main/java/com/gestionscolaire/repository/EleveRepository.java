package com.gestionscolaire.repository;

import com.gestionscolaire.entity.Eleve;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface EleveRepository extends JpaRepository<Eleve, Long> {

    Optional<Eleve> findByCodeMassarIgnoreCase(String codeMassar);

    Optional<Eleve> findByUtilisateurId(Long utilisateurId);
}
