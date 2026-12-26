package com.gestionscolaire.controller;

import com.gestionscolaire.dto.EleveFormulaireDto;
import com.gestionscolaire.dto.ListeElevesDto;
import com.gestionscolaire.dto.ResultatEnregistrementEleve;
import com.gestionscolaire.entity.StatutInscription;
import com.gestionscolaire.exception.RegleMetierException;
import com.gestionscolaire.service.ComptePrincipal;
import com.gestionscolaire.service.EleveService;
import com.gestionscolaire.service.ProfilConnecteService;
import jakarta.validation.Valid;
import org.springframework.beans.propertyeditors.StringTrimmerEditor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.nio.charset.StandardCharsets;

@Controller
@RequestMapping("/admin/eleves")
@PreAuthorize("hasRole('ADMIN')")
public class EleveController {

    private final EleveService eleveService;
    private final ProfilConnecteService profilConnecteService;

    public EleveController(EleveService eleveService, ProfilConnecteService profilConnecteService) {
        this.eleveService = eleveService;
        this.profilConnecteService = profilConnecteService;
    }

    @InitBinder
    public void initBinder(WebDataBinder binder) {
        binder.registerCustomEditor(String.class, new StringTrimmerEditor(true));
    }

    @GetMapping
    public String liste(@RequestParam(required = false) String q,
                        @RequestParam(required = false) Long classe,
                        @RequestParam(required = false) StatutInscription statut,
                        @RequestParam(defaultValue = "0") int page,
                        @AuthenticationPrincipal ComptePrincipal compte,
                        Model modele) {
        ListeElevesDto liste = eleveService.listerEleves(q, classe, statut, page);

        modele.addAttribute("titre", "Élèves");
        modele.addAttribute("role", compte.getRole().name());
        modele.addAttribute("active", "eleves");
        modele.addAttribute("filAriane", "Accueil / Élèves");
        modele.addAttribute("recherche", liste.getQ() == null ? "" : liste.getQ());
        modele.addAttribute("utilisateur", profilConnecteService.pour(compte));
        modele.addAttribute("liste", liste);
        return "admin/eleves/liste";
    }

    @GetMapping("/export")
    public ResponseEntity<byte[]> exporter(@RequestParam(required = false) String q,
                                           @RequestParam(required = false) Long classe,
                                           @RequestParam(required = false) StatutInscription statut) {
        byte[] csv = eleveService.exporterCsv(q, classe, statut);
        ContentDisposition disposition = ContentDisposition.attachment()
                .filename("eleves.csv", StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(csv);
    }

    @GetMapping("/nouveau")
    public String nouveau(@AuthenticationPrincipal ComptePrincipal compte, Model modele) {
        return afficherFormulaire(eleveService.preparerNouvelEleve(), false, modele, compte);
    }

    @PostMapping
    public String ajouter(@Valid @ModelAttribute("formulaire") EleveFormulaireDto formulaire,
                          BindingResult resultat,
                          @AuthenticationPrincipal ComptePrincipal compte,
                          RedirectAttributes redirection,
                          Model modele) {
        if (resultat.hasErrors()) {
            return afficherFormulaire(formulaire, false, modele, compte);
        }
        try {
            ResultatEnregistrementEleve resultatEnregistrement = eleveService.ajouterEleve(formulaire);
            redirection.addFlashAttribute("succes", messageSucces(formulaire, resultatEnregistrement, false));
            return "redirect:/admin/eleves?q=" + resultatEnregistrement.codeMassar();
        } catch (RegleMetierException exception) {
            ajouterErreur(resultat, exception);
            return afficherFormulaire(formulaire, false, modele, compte);
        }
    }

    @GetMapping("/{id}/modifier")
    public String modifier(@PathVariable Long id,
                           @AuthenticationPrincipal ComptePrincipal compte,
                           Model modele) {
        EleveFormulaireDto formulaire = eleveService.preparerModification(id);
        return afficherFormulaire(formulaire, true, modele, compte);
    }

    @PostMapping("/{id}/modifier")
    public String enregistrerModification(@PathVariable Long id,
                                          @Valid @ModelAttribute("formulaire") EleveFormulaireDto formulaire,
                                          BindingResult resultat,
                                          @AuthenticationPrincipal ComptePrincipal compte,
                                          RedirectAttributes redirection,
                                          Model modele) {
        formulaire.setId(id);
        if (resultat.hasErrors()) {
            return afficherFormulaire(formulaire, true, modele, compte);
        }
        try {
            ResultatEnregistrementEleve resultatEnregistrement = eleveService.modifierEleve(id, formulaire);
            redirection.addFlashAttribute("succes", messageSucces(formulaire, resultatEnregistrement, true));
            return "redirect:/admin/eleves?q=" + resultatEnregistrement.codeMassar();
        } catch (RegleMetierException exception) {
            ajouterErreur(resultat, exception);
            return afficherFormulaire(formulaire, true, modele, compte);
        }
    }

    private String afficherFormulaire(EleveFormulaireDto formulaire, boolean modification,
                                      Model modele, ComptePrincipal compte) {
        modele.addAttribute("titre", modification ? "Modifier l'élève" : "Nouvel élève");
        modele.addAttribute("titrePage", modification ? "Modifier l'élève" : "Nouvel élève");
        modele.addAttribute("role", compte.getRole().name());
        modele.addAttribute("active", "eleves");
        modele.addAttribute("filAriane", modification ? "Accueil / Élèves / Modifier l'élève" : "Accueil / Élèves / Nouvel élève");
        modele.addAttribute("recherche", "");
        modele.addAttribute("utilisateur", profilConnecteService.pour(compte));
        modele.addAttribute("modification", modification);
        modele.addAttribute("actionFormulaire",
                modification ? "/admin/eleves/" + formulaire.getId() + "/modifier" : "/admin/eleves");
        modele.addAttribute("classes", eleveService.classesDisponibles());
        modele.addAttribute("niveaux", eleveService.niveauxDisponibles());
        modele.addAttribute("formulaire", formulaire);
        eleveService.nomParentExistant(formulaire.getParentEmail())
                .ifPresent(nom -> modele.addAttribute("parentExistantNom", nom));
        return "admin/eleves/formulaire";
    }

    private void ajouterErreur(BindingResult resultat, RegleMetierException exception) {
        if (exception.getChamp() != null) {
            resultat.rejectValue(exception.getChamp(), "metier", exception.getMessage());
        } else {
            resultat.reject("metier", exception.getMessage());
        }
    }

    private String messageSucces(EleveFormulaireDto formulaire, ResultatEnregistrementEleve resultat, boolean modification) {
        String eleve = formulaire.getPrenom() + " " + formulaire.getNom();
        String message = modification
                ? "Les informations de l'élève " + eleve + " ont été mises à jour."
                : "L'élève " + eleve + " a été ajouté avec succès (inscription En attente).";

        if (resultat.nomParentReutilise() != null) {
            message += " Le parent existant « " + resultat.nomParentReutilise()
                    + " » a été réutilisé (e-mail déjà enregistré) ; son nom n'a pas été modifié.";
        } else {
            message += " Le parent " + formulaire.getParentNomComplet() + " a été créé et rattaché à l'élève.";
        }
        return message;
    }
}
