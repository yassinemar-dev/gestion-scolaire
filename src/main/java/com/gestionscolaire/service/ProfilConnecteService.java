package com.gestionscolaire.service;

import com.gestionscolaire.dto.UtilisateurConnecteDto;
import com.gestionscolaire.entity.Enseignant;
import com.gestionscolaire.entity.Matiere;
import com.gestionscolaire.entity.Role;
import com.gestionscolaire.repository.EnseignantRepository;
import com.gestionscolaire.repository.EnseignementRepository;
import com.gestionscolaire.repository.InscriptionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
public class ProfilConnecteService {

    private final EnseignantRepository enseignantRepository;
    private final EnseignementRepository enseignementRepository;
    private final InscriptionRepository inscriptionRepository;

    public ProfilConnecteService(EnseignantRepository enseignantRepository,
                                 EnseignementRepository enseignementRepository,
                                 InscriptionRepository inscriptionRepository) {
        this.enseignantRepository = enseignantRepository;
        this.enseignementRepository = enseignementRepository;
        this.inscriptionRepository = inscriptionRepository;
    }

    @Transactional(readOnly = true)
    public UtilisateurConnecteDto pour(ComptePrincipal compte) {
        String initiales = initiale(compte.getPrenom()) + initiale(compte.getNom());
        String nomComplet = compte.getPrenom() + " " + compte.getNom();

        String libelleRole = switch (compte.getRole()) {
            case ADMIN -> "Administratrice";
            case ENSEIGNANT -> libelleEnseignant(compte);
            case ELEVE -> libelleEleve(compte);
            case PARENT -> "Parent";
        };

        String couleurAvatar = switch (compte.getRole()) {
            case ADMIN -> "sarcelle";
            case ENSEIGNANT -> "violet";
            case ELEVE -> "orange";
            case PARENT -> "bleu";
        };

        return new UtilisateurConnecteDto(initiales, nomComplet, libelleRole, couleurAvatar);
    }

    private String libelleEnseignant(ComptePrincipal compte) {
        List<Matiere> matieres = enseignantRepository.findByUtilisateurId(compte.getId())
                .map(Enseignant::getId)
                .map(enseignementRepository::trouverMatieresParEnseignantId)
                .orElse(List.of());
        if (matieres.isEmpty()) {
            return "Enseignant";
        }
        String nom = matieres.get(0).getNom();
        if ("Mathématiques".equals(nom)) {
            nom = "Maths";
        }
        return "Enseignant · " + nom;
    }

    private String libelleEleve(ComptePrincipal compte) {
        return inscriptionRepository.trouverActiveParUtilisateurId(compte.getId())
                .map(inscription -> "Élève · " + inscription.getClasse().getNom())
                .orElse("Élève");
    }

    private String initiale(String texte) {
        if (texte == null || texte.isBlank()) {
            return "";
        }
        return texte.trim().substring(0, 1).toUpperCase(Locale.ROOT);
    }
}
