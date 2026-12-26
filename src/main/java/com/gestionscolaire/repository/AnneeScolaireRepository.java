package com.gestionscolaire.repository;

import com.gestionscolaire.entity.AnneeScolaire;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AnneeScolaireRepository extends JpaRepository<AnneeScolaire, Long> {

    Optional<AnneeScolaire> findByActiveTrue();

    Optional<AnneeScolaire> findByLibelle(String libelle);

    List<AnneeScolaire> findAllByOrderByDateDebutDesc();
}
