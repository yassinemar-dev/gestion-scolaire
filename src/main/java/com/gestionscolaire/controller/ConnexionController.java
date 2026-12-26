package com.gestionscolaire.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Affiche l'écran de connexion statique (étape 2).
 * L'authentification sera branchée à l'étape 3.
 */
@Controller
public class ConnexionController {

    private static final String EMAIL_ADMIN_DEMO = "n.chraibi@ibnkhaldoun.ma";

    private final boolean modeDemo;

    public ConnexionController(@Value("${app.demo.enabled:false}") boolean modeDemo) {
        this.modeDemo = modeDemo;
    }

    @GetMapping("/")
    public String accueil() {
        return "redirect:/login";
    }

    @GetMapping("/login")
    public String connexion(Model modele) {
        modele.addAttribute("modeDemo", modeDemo);
        modele.addAttribute("emailDemo", modeDemo ? EMAIL_ADMIN_DEMO : "");
        return "auth/connexion";
    }
}
