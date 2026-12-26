package com.gestionscolaire.controller;

import com.gestionscolaire.service.ComptePrincipal;
import com.gestionscolaire.service.DashboardAdminService;
import com.gestionscolaire.service.DashboardEleveService;
import com.gestionscolaire.service.DashboardEnseignantService;
import com.gestionscolaire.service.DashboardParentService;
import com.gestionscolaire.service.ProfilConnecteService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Tableaux de bord administrateur, enseignant, élève et parent.
 */
@Controller
public class TableauDeBordController {

    private final ProfilConnecteService profilConnecteService;
    private final DashboardAdminService dashboardAdminService;
    private final DashboardEnseignantService dashboardEnseignantService;
    private final DashboardEleveService dashboardEleveService;
    private final DashboardParentService dashboardParentService;

    public TableauDeBordController(ProfilConnecteService profilConnecteService,
                                   DashboardAdminService dashboardAdminService,
                                   DashboardEnseignantService dashboardEnseignantService,
                                   DashboardEleveService dashboardEleveService,
                                   DashboardParentService dashboardParentService) {
        this.profilConnecteService = profilConnecteService;
        this.dashboardAdminService = dashboardAdminService;
        this.dashboardEnseignantService = dashboardEnseignantService;
        this.dashboardEleveService = dashboardEleveService;
        this.dashboardParentService = dashboardParentService;
    }

    @GetMapping("/admin")
    public String espaceAdmin(@AuthenticationPrincipal ComptePrincipal compte, Model modele) {
        modele.addAttribute("titre", "Tableau de bord");
        modele.addAttribute("role", compte.getRole().name());
        modele.addAttribute("active", "dashboard");
        modele.addAttribute("filAriane", "Accueil / Tableau de bord");
        modele.addAttribute("recherche", "");
        modele.addAttribute("utilisateur", profilConnecteService.pour(compte));
        modele.addAttribute("tableauBord", dashboardAdminService.charger());
        return "admin/tableau-de-bord";
    }

    @GetMapping("/enseignant")
    public String espaceEnseignant(@AuthenticationPrincipal ComptePrincipal compte, Model modele) {
        modele.addAttribute("titre", "Tableau de bord");
        modele.addAttribute("role", compte.getRole().name());
        modele.addAttribute("active", "dashboard");
        modele.addAttribute("filAriane", "Accueil / Tableau de bord");
        modele.addAttribute("recherche", "");
        modele.addAttribute("utilisateur", profilConnecteService.pour(compte));
        modele.addAttribute("salutation", "Bonjour " + compte.getPrenom());
        modele.addAttribute("tableauBord", dashboardEnseignantService.charger(compte));
        return "enseignant/tableau-de-bord";
    }

    @GetMapping("/eleve")
    public String espaceEleve(@AuthenticationPrincipal ComptePrincipal compte, Model modele) {
        modele.addAttribute("titre", "Tableau de bord");
        modele.addAttribute("role", compte.getRole().name());
        modele.addAttribute("active", "dashboard");
        modele.addAttribute("filAriane", "Accueil / Tableau de bord");
        modele.addAttribute("recherche", "");
        modele.addAttribute("utilisateur", profilConnecteService.pour(compte));
        modele.addAttribute("salutation", "Bonjour " + compte.getPrenom());
        modele.addAttribute("tableauBord", dashboardEleveService.charger(compte));
        return "eleve/tableau-de-bord";
    }

    @GetMapping("/parent")
    public String espaceParent(@AuthenticationPrincipal ComptePrincipal compte, Model modele) {
        modele.addAttribute("titre", "Tableau de bord");
        modele.addAttribute("role", compte.getRole().name());
        modele.addAttribute("active", "dashboard");
        modele.addAttribute("filAriane", "Accueil / Tableau de bord");
        modele.addAttribute("recherche", "");
        modele.addAttribute("utilisateur", profilConnecteService.pour(compte));
        modele.addAttribute("salutation", "Bonjour M. " + compte.getNom());
        modele.addAttribute("tableauBord", dashboardParentService.charger(compte));
        return "parent/tableau-de-bord";
    }
}
