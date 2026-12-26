package com.gestionscolaire.repository;

import com.gestionscolaire.entity.Enseignant;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface EnseignantRepository extends JpaRepository<Enseignant, Long> {

    Optional<Enseignant> findByUtilisateurId(Long utilisateurId);
}
