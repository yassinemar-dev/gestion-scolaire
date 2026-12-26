package com.gestionscolaire.service;

import com.gestionscolaire.dto.UtilisateurConnecteDto;
import com.gestionscolaire.entity.Role;
import org.springframework.stereotype.Service;

import java.util.Locale;

@Service
public class ProfilConnecteService {

    public UtilisateurConnecteDto pour(ComptePrincipal compte) {
        String initiales = initiale(compte.getPrenom()) + initiale(compte.getNom());
        String nomComplet = compte.getPrenom() + " " + compte.getNom();

        String libelleRole = switch (compte.getRole()) {
            case ADMIN -> "Administratrice";
            case ENSEIGNANT -> "Enseignant";
            case ELEVE -> "Élève";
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

    private String initiale(String texte) {
        if (texte == null || texte.isBlank()) {
            return "";
        }
        return texte.trim().substring(0, 1).toUpperCase(Locale.ROOT);
    }
}
