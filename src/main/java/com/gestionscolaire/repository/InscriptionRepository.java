package com.gestionscolaire.repository;

import com.gestionscolaire.entity.Inscription;
import com.gestionscolaire.entity.StatutInscription;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface InscriptionRepository extends JpaRepository<Inscription, Long> {

    Optional<Inscription> findByEleveIdAndAnneeScolaireId(Long eleveId, Long anneeScolaireId);

    @Query("""
            select i from Inscription i
            join fetch i.classe c
            where i.eleve.utilisateur.id = :utilisateurId
              and i.anneeScolaire.active = true
            """)
    Optional<Inscription> trouverActiveParUtilisateurId(@Param("utilisateurId") Long utilisateurId);

    List<Inscription> findByClasseIdAndAnneeScolaireIdOrderByIdAsc(Long classeId, Long anneeScolaireId);

    List<Inscription> findByAnneeScolaireId(Long anneeScolaireId);

    long countByAnneeScolaireId(Long anneeScolaireId);

    @Query(value = """
            select i from Inscription i
            join fetch i.eleve e
            join fetch i.classe c
            where i.anneeScolaire.id = :anneeId
              and (:classeId is null or c.id = :classeId)
              and (:statut is null or i.statut = :statut)
              and (:q is null
                   or lower(e.nom) like lower(concat('%', :q, '%'))
                   or lower(e.prenom) like lower(concat('%', :q, '%'))
                   or lower(e.codeMassar) like lower(concat('%', :q, '%')))
            order by e.id asc
            """,
            countQuery = """
            select count(i) from Inscription i
            join i.eleve e
            join i.classe c
            where i.anneeScolaire.id = :anneeId
              and (:classeId is null or c.id = :classeId)
              and (:statut is null or i.statut = :statut)
              and (:q is null
                   or lower(e.nom) like lower(concat('%', :q, '%'))
                   or lower(e.prenom) like lower(concat('%', :q, '%'))
                   or lower(e.codeMassar) like lower(concat('%', :q, '%')))
            """)
    Page<Inscription> rechercherEleves(@Param("anneeId") Long anneeId,
                                       @Param("q") String q,
                                       @Param("classeId") Long classeId,
                                       @Param("statut") StatutInscription statut,
                                       Pageable pageable);

    @Query("""
            select i from Inscription i
            join fetch i.eleve e
            join fetch i.classe c
            where i.anneeScolaire.id = :anneeId
              and (:classeId is null or c.id = :classeId)
              and (:statut is null or i.statut = :statut)
              and (:q is null
                   or lower(e.nom) like lower(concat('%', :q, '%'))
                   or lower(e.prenom) like lower(concat('%', :q, '%'))
                   or lower(e.codeMassar) like lower(concat('%', :q, '%')))
            order by e.id asc
            """)
    List<Inscription> rechercherTousEleves(@Param("anneeId") Long anneeId,
                                           @Param("q") String q,
                                           @Param("classeId") Long classeId,
                                           @Param("statut") StatutInscription statut);

    @Query("""
            select i from Inscription i
            join fetch i.eleve e
            where i.classe.id = :classeId
              and i.anneeScolaire.id = :anneeId
            order by i.id asc
            """)
    List<Inscription> trouverPourSaisieNotes(@Param("classeId") Long classeId, @Param("anneeId") Long anneeId);

    @Query("""
            select i from Inscription i
            join fetch i.eleve e
            join fetch i.classe c
            join fetch i.anneeScolaire a
            where i.eleve.id = :eleveId
              and i.anneeScolaire.id = :anneeId
            """)
    Optional<Inscription> trouverPourBulletin(@Param("eleveId") Long eleveId, @Param("anneeId") Long anneeId);

    @Query("""
            select i from Inscription i
            join fetch i.eleve e
            join fetch i.classe c
            where i.anneeScolaire.id = :anneeId
              and e.id in (
                  select e2.id from Parent p join p.eleves e2 where p.id = :parentId
              )
            order by e.prenom asc, e.nom asc, e.id asc
            """)
    List<Inscription> trouverEnfantsPourBulletins(@Param("parentId") Long parentId,
                                                  @Param("anneeId") Long anneeId);

    @Query("""
            select i from Inscription i
            join fetch i.eleve e
            join fetch i.classe c
            join fetch i.anneeScolaire a
            order by i.dateInscription desc, i.id asc
            """)
    List<Inscription> rechercherRecentes(Pageable pageable);

    @Query("""
            select count(i) from Inscription i
            where i.anneeScolaire.id = :anneeId
              and not exists (
                  select 1 from Parent p join p.eleves e
                  where e.id = i.eleve.id
              )
            """)
    long compterInscriptionsSansParent(@Param("anneeId") Long anneeId);

    @Query("""
            select i.classe.id, count(i.id)
            from Inscription i
            where i.anneeScolaire.id = :anneeId
              and i.statut <> :statutExclu
              and i.classe.id in (
                  select en.classe.id from Enseignement en
                  where en.enseignant.id = :enseignantId
                    and en.classe.anneeScolaire.id = :anneeId
              )
            group by i.classe.id
            """)
    List<Object[]> compterEffectifsParClasseEnseignant(@Param("anneeId") Long anneeId,
                                                       @Param("enseignantId") Long enseignantId,
                                                       @Param("statutExclu") StatutInscription statutExclu);
}
