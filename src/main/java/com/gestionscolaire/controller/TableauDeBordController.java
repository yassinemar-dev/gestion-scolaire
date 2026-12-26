package com.gestionscolaire.controller;

import com.gestionscolaire.service.ComptePrincipal;
import com.gestionscolaire.service.ProfilConnecteService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Pages d'attente de l'étape 3 : elles servent uniquement à vérifier
 * l'authentification et la redirection par rôle. Elles seront remplacées
 * par les tableaux de bord des étapes 10 à 12.
 */
@Controller
public class TableauDeBordController {

    private final ProfilConnecteService profilConnecteService;

    public TableauDeBordController(ProfilConnecteService profilConnecteService) {
        this.profilConnecteService = profilConnecteService;
    }

    @GetMapping("/admin")
    public String espaceAdmin(@AuthenticationPrincipal ComptePrincipal compte, Model modele) {
        return pageAttente(compte, "Administrateur", modele);
    }

    @GetMapping("/enseignant")
    public String espaceEnseignant(@AuthenticationPrincipal ComptePrincipal compte, Model modele) {
        return pageAttente(compte, "Enseignant", modele);
    }

    @GetMapping("/eleve")
    public String espaceEleve(@AuthenticationPrincipal ComptePrincipal compte, Model modele) {
        return pageAttente(compte, "Élève", modele);
    }

    @GetMapping("/parent")
    public String espaceParent(@AuthenticationPrincipal ComptePrincipal compte, Model modele) {
        return pageAttente(compte, "Parent", modele);
    }

    private String pageAttente(ComptePrincipal compte, String espace, Model modele) {
        modele.addAttribute("titre", "Tableau de bord");
        modele.addAttribute("role", compte.getRole().name());
        modele.addAttribute("active", "dashboard");
        modele.addAttribute("filAriane", "Accueil / Tableau de bord");
        modele.addAttribute("utilisateur", profilConnecteService.pour(compte));
        modele.addAttribute("espace", espace);
        return "attente/tableau-de-bord";
    }
}
