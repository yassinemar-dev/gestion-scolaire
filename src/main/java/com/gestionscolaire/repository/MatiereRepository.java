package com.gestionscolaire.repository;

import com.gestionscolaire.entity.Matiere;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MatiereRepository extends JpaRepository<Matiere, Long> {

    List<Matiere> findAllByOrderByOrdreAsc();
}
