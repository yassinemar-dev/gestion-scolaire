package com.gestionscolaire.repository;

import com.gestionscolaire.dto.ParentNomDto;
import com.gestionscolaire.entity.Parent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ParentRepository extends JpaRepository<Parent, Long> {

    Optional<Parent> findByEmailIgnoreCase(String email);

    Optional<Parent> findByUtilisateurId(Long utilisateurId);

    List<Parent> findByElevesId(Long eleveId);

    @Query("""
            select new com.gestionscolaire.dto.ParentNomDto(pe.id, p.nomComplet)
            from Parent p
            join p.eleves pe
            where pe.id in :eleveIds
            order by p.id asc
            """)
    List<ParentNomDto> trouverNomsParEleveIds(@Param("eleveIds") Collection<Long> eleveIds);
}
