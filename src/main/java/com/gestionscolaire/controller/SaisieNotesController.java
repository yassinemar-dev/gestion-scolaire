package com.gestionscolaire.controller;

import com.gestionscolaire.dto.NotesPageDto;
import com.gestionscolaire.entity.Role;
import com.gestionscolaire.service.ComptePrincipal;
import com.gestionscolaire.service.ProfilConnecteService;
import com.gestionscolaire.service.SaisieNotesService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.LinkedHashMap;
import java.util.Map;

@Controller
@PreAuthorize("hasAnyRole('ADMIN','ENSEIGNANT')")
public class SaisieNotesController {

    private final SaisieNotesService saisieNotesService;
    private final ProfilConnecteService profilConnecteService;

    public SaisieNotesController(SaisieNotesService saisieNotesService,
                                 ProfilConnecteService profilConnecteService) {
        this.saisieNotesService = saisieNotesService;
        this.profilConnecteService = profilConnecteService;
    }

    @GetMapping({"/admin/notes", "/enseignant/notes"})
    public String page(@RequestParam(required = false) Long classe,
                       @RequestParam(required = false) Long matiere,
                       @RequestParam(required = false) Long evaluation,
                       @AuthenticationPrincipal ComptePrincipal compte,
                       Model modele) {
        NotesPageDto notesPage = saisieNotesService.preparerPage(classe, matiere, evaluation, compte);
        return afficher(notesPage, compte, modele);
    }

    @PostMapping({"/admin/notes", "/enseignant/notes"})
    public String enregistrer(@RequestParam(required = false) Long classe,
                              @RequestParam(required = false) Long matiere,
                              @RequestParam(required = false) Long evaluation,
                              @RequestParam Map<String, String> parametres,
                              @AuthenticationPrincipal ComptePrincipal compte,
                              RedirectAttributes redirection,
                              Model modele) {
        Map<String, String> saisies = new LinkedHashMap<>();
        for (Map.Entry<String, String> entree : parametres.entrySet()) {
            if (entree.getKey().startsWith("note_")) {
                saisies.put(entree.getKey().substring("note_".length()), entree.getValue());
            }
        }

        NotesPageDto resultat = saisieNotesService.enregistrer(classe, matiere, evaluation, saisies, compte);
        if (resultat.isEnregistrementEffectue()) {
            redirection.addFlashAttribute("succes", "Notes enregistrées pour " + resultat.getClasseNom()
                    + " – " + resultat.getEvaluationLibelle() + ".");
            return "redirect:" + cheminBase(compte) + "?classe=" + resultat.getClasseId()
                    + "&matiere=" + resultat.getMatiereId() + "&evaluation=" + resultat.getEvaluationId();
        }
        return afficher(resultat, compte, modele);
    }

    private String afficher(NotesPageDto notesPage, ComptePrincipal compte, Model modele) {
        boolean administrateur = compte.getRole() == Role.ADMIN;
        modele.addAttribute("titre", "Saisie des notes");
        modele.addAttribute("role", compte.getRole().name());
        modele.addAttribute("active", "notes");
        modele.addAttribute("filAriane", administrateur ? "Accueil / Notes" : "Accueil / Saisie des notes");
        modele.addAttribute("recherche", "");
        modele.addAttribute("utilisateur", profilConnecteService.pour(compte));
        modele.addAttribute("sousTitre", administrateur
                ? "Toutes les classes sont proposées."
                : "Seules les classes qui vous sont affectées sont proposées.");
        modele.addAttribute("actionNotes", cheminBase(compte));
        modele.addAttribute("notesPage", notesPage);
        return "notes/saisie";
    }

    private String cheminBase(ComptePrincipal compte) {
        return compte.getRole() == Role.ADMIN ? "/admin/notes" : "/enseignant/notes";
    }
}
