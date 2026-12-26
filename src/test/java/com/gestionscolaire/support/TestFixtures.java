package com.gestionscolaire.support;

import com.gestionscolaire.entity.AnneeScolaire;
import com.gestionscolaire.entity.Appreciation;
import com.gestionscolaire.entity.Classe;
import com.gestionscolaire.entity.DecisionConseil;
import com.gestionscolaire.entity.Eleve;
import com.gestionscolaire.entity.Enseignant;
import com.gestionscolaire.entity.Enseignement;
import com.gestionscolaire.entity.Evaluation;
import com.gestionscolaire.entity.Inscription;
import com.gestionscolaire.entity.Matiere;
import com.gestionscolaire.entity.Note;
import com.gestionscolaire.entity.Parent;
import com.gestionscolaire.entity.Role;
import com.gestionscolaire.entity.Sexe;
import com.gestionscolaire.entity.StatutInscription;
import com.gestionscolaire.entity.Utilisateur;
import com.gestionscolaire.service.ComptePrincipal;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Fabrique de données en mémoire pour les tests unitaires et web.
 * Aucun accès à la base de démonstration.
 */
public final class TestFixtures {

    private TestFixtures() {
    }

    public static <T> T avecId(T entite, Long id) {
        ReflectionTestUtils.setField(entite, "id", id);
        return entite;
    }

    public static ComptePrincipal compte(Long id, Role role) {
        return new ComptePrincipal(utilisateur(id, role));
    }

    public static Utilisateur utilisateur(Long id, Role role) {
        String prefixe = role.name().toLowerCase();
        return avecId(new Utilisateur(prefixe + id + "@test.local", "$2a$10$hash", "Nom" + id,
                "Prenom" + id, role, true), id);
    }

    public static AnneeScolaire annee(Long id) {
        return avecId(new AnneeScolaire("2026-2027", LocalDate.of(2026, 9, 1),
                LocalDate.of(2027, 6, 30), true), id);
    }

    public static Classe classe(Long id, String nom, String niveau, AnneeScolaire annee) {
        return avecId(new Classe(nom, niveau, annee), id);
    }

    public static Matiere matiere(Long id, String nom, int ordre) {
        return avecId(new Matiere(nom, ordre), id);
    }

    public static Enseignant enseignant(Long id, Utilisateur utilisateur) {
        return avecId(new Enseignant("Alaoui", "Karim", utilisateur), id);
    }

    public static Enseignement enseignement(Long id, Enseignant enseignant, Classe classe,
                                            Matiere matiere, String coefficient) {
        return avecId(new Enseignement(enseignant, classe, matiere, decimal(coefficient)), id);
    }

    public static Evaluation evaluation(Long id, Enseignement enseignement, String libelle,
                                        int semestre, LocalDate date, String coefficient) {
        return avecId(new Evaluation(enseignement, libelle, semestre, date, decimal(coefficient)), id);
    }

    public static Eleve eleve(Long id, String nom, String prenom, String codeMassar, Utilisateur utilisateur) {
        return avecId(new Eleve(nom, prenom, LocalDate.of(2011, 5, 12), codeMassar, Sexe.FEMININ, utilisateur), id);
    }

    public static Parent parent(Long id, String nomComplet, String email, Utilisateur utilisateur) {
        return avecId(new Parent(nomComplet, email, utilisateur), id);
    }

    public static Inscription inscription(Long id, Eleve eleve, Classe classe,
                                          AnneeScolaire annee, StatutInscription statut) {
        return avecId(new Inscription(eleve, classe, annee, LocalDate.of(2026, 9, 7), statut), id);
    }

    public static Note note(Long id, Evaluation evaluation, Inscription inscription, String valeur) {
        return avecId(new Note(evaluation, inscription, decimal(valeur)), id);
    }

    public static Appreciation appreciation(Long id, Eleve eleve, Matiere matiere, AnneeScolaire annee,
                                             int semestre, String texte) {
        return avecId(new Appreciation(eleve, matiere, annee, semestre, texte), id);
    }

    public static DecisionConseil decision(Long id, Eleve eleve, AnneeScolaire annee, int semestre,
                                           String decision) {
        return avecId(new DecisionConseil(eleve, annee, semestre, decision), id);
    }

    public static BigDecimal decimal(String valeur) {
        return new BigDecimal(valeur.replace(',', '.'));
    }
}
