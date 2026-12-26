package com.gestionscolaire.repository;

import com.gestionscolaire.entity.Parent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ParentRepository extends JpaRepository<Parent, Long> {

    Optional<Parent> findByEmailIgnoreCase(String email);

    Optional<Parent> findByUtilisateurId(Long utilisateurId);

    List<Parent> findByElevesId(Long eleveId);
}
