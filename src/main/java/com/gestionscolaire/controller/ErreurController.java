package com.gestionscolaire.controller;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.boot.webmvc.error.ErrorController;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * Affiche les pages d'erreur 403, 404 et 500 sans exposer de message
 * technique, de trace ni d'URL interne.
 */
@Controller
public class ErreurController implements ErrorController {

    @RequestMapping("/error")
    public String erreur(HttpServletRequest requete, HttpServletResponse reponse) {
        Object attribut = requete.getAttribute(RequestDispatcher.ERROR_STATUS_CODE);
        int statut = attribut instanceof Integer valeur ? valeur : 500;
        int statutPage;
        if (statut == 403) {
            statutPage = 403;
        } else if (statut == 404) {
            statutPage = 404;
        } else {
            statutPage = 500;
        }
        reponse.setStatus(statutPage);
        return "error/" + statutPage;
    }
}
