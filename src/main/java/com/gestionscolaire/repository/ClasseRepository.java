package com.gestionscolaire.repository;

import com.gestionscolaire.entity.Classe;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ClasseRepository extends JpaRepository<Classe, Long> {

    List<Classe> findByAnneeScolaireIdOrderByIdAsc(Long anneeScolaireId);

    Optional<Classe> findByNomAndAnneeScolaireId(String nom, Long anneeScolaireId);

    @Query("""
            select c.niveau, count(distinct c.id), count(i.id)
            from Classe c
            left join Inscription i on i.classe = c and i.anneeScolaire.id = :anneeId
            where c.anneeScolaire.id = :anneeId
            group by c.niveau
            """)
    List<Object[]> compterClassesEtEffectifsParNiveau(@Param("anneeId") Long anneeId);
}
