package com.gestionscolaire.controller;

import com.gestionscolaire.dto.ListeElevesDto;
import com.gestionscolaire.entity.StatutInscription;
import com.gestionscolaire.service.ComptePrincipal;
import com.gestionscolaire.service.EleveService;
import com.gestionscolaire.service.ProfilConnecteService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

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
}
