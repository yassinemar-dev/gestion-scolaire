package com.gestionscolaire.controller;

import com.gestionscolaire.dto.InscriptionsPageDto;
import com.gestionscolaire.dto.ResultatInscriptionDto;
import com.gestionscolaire.exception.RegleMetierException;
import com.gestionscolaire.service.ComptePrincipal;
import com.gestionscolaire.service.InscriptionService;
import com.gestionscolaire.service.ProfilConnecteService;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/inscriptions")
@PreAuthorize("hasRole('ADMIN')")
public class InscriptionController {

    private final InscriptionService inscriptionService;
    private final ProfilConnecteService profilConnecteService;

    public InscriptionController(InscriptionService inscriptionService,
                                 ProfilConnecteService profilConnecteService) {
        this.inscriptionService = inscriptionService;
        this.profilConnecteService = profilConnecteService;
    }

    @GetMapping
    public String page(@RequestParam(required = false) Long annee,
                       @AuthenticationPrincipal ComptePrincipal compte,
                       Model modele) {
        InscriptionsPageDto page = inscriptionService.preparerPage(annee, null, null);
        return afficher(page, null, modele, compte);
    }

    @PostMapping
    public String inscrire(@RequestParam(required = false) Long eleveId,
                           @RequestParam(required = false) Long classeId,
                           @RequestParam(required = false) Long anneeId,
                           @AuthenticationPrincipal ComptePrincipal compte,
                           RedirectAttributes redirection,
                           Model modele) {
        try {
            ResultatInscriptionDto resultat = inscriptionService.inscrire(eleveId, classeId, anneeId);
            redirection.addFlashAttribute("succes", messageSucces(resultat));
            return "redirect:/admin/inscriptions?annee=" + anneeId;
        } catch (RegleMetierException exception) {
            return afficher(inscriptionService.preparerPage(anneeId, eleveId, classeId),
                    exception.getMessage(), modele, compte);
        } catch (DataIntegrityViolationException exception) {
            return afficher(inscriptionService.preparerPage(anneeId, eleveId, classeId),
                    "Cette inscription existe déjà pour cette année.", modele, compte);
        } catch (ConcurrencyFailureException exception) {
            return afficher(inscriptionService.preparerPage(anneeId, eleveId, classeId),
                    "L'inscription est en cours de traitement, veuillez réessayer.", modele, compte);
        }
    }

    private String afficher(InscriptionsPageDto page, String erreur, Model modele, ComptePrincipal compte) {
        modele.addAttribute("titre", "Inscriptions");
        modele.addAttribute("role", compte.getRole().name());
        modele.addAttribute("active", "inscriptions");
        modele.addAttribute("filAriane", "Accueil / Inscriptions");
        modele.addAttribute("recherche", "");
        modele.addAttribute("utilisateur", profilConnecteService.pour(compte));
        modele.addAttribute("inscriptionsPage", page);
        if (erreur != null) {
            modele.addAttribute("erreur", erreur);
        }
        return "admin/inscriptions/index";
    }

    private String messageSucces(ResultatInscriptionDto resultat) {
        if (resultat.creation()) {
            return "L'inscription de " + resultat.eleveNomComplet() + " a été créée et validée en "
                    + resultat.classeNom() + " (" + resultat.anneeLibelle() + ").";
        }
        return "L'inscription de " + resultat.eleveNomComplet() + " a été validée en "
                + resultat.classeNom() + " (" + resultat.anneeLibelle() + ").";
    }
}
