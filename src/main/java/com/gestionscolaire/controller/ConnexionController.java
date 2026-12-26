package com.gestionscolaire.controller;

import com.gestionscolaire.service.ComptePrincipal;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class ConnexionController {

    private static final String EMAIL_ADMIN_DEMO = "n.chraibi@ibnkhaldoun.ma";

    private final boolean modeDemo;

    public ConnexionController(@Value("${app.demo.enabled:false}") boolean modeDemo) {
        this.modeDemo = modeDemo;
    }

    @GetMapping("/")
    public String accueil(Authentication authentification) {
        if (authentification != null && authentification.getPrincipal() instanceof ComptePrincipal compte) {
            return "redirect:" + compte.getRole().getAccueil();
        }
        return "redirect:/login";
    }

    @GetMapping("/login")
    public String connexion(Model modele) {
        modele.addAttribute("modeDemo", modeDemo);
        modele.addAttribute("emailDemo", modeDemo ? EMAIL_ADMIN_DEMO : "");
        return "auth/connexion";
    }
}
