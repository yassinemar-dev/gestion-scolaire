package com.gestionscolaire.repository;

import com.gestionscolaire.entity.Classe;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ClasseRepository extends JpaRepository<Classe, Long> {

    List<Classe> findByAnneeScolaireIdOrderByIdAsc(Long anneeScolaireId);

    Optional<Classe> findByNomAndAnneeScolaireId(String nom, Long anneeScolaireId);
}
