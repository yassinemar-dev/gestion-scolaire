package com.gestionscolaire.controller;

import com.gestionscolaire.dto.BulletinDto;
import com.gestionscolaire.dto.ListeBulletinsDto;
import com.gestionscolaire.exception.AccesRefuseException;
import com.gestionscolaire.service.BulletinPdfService;
import com.gestionscolaire.service.BulletinService;
import com.gestionscolaire.service.ComptePrincipal;
import com.gestionscolaire.service.ProfilConnecteService;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.nio.charset.StandardCharsets;

@Controller
@PreAuthorize("hasAnyRole('ADMIN','ELEVE','PARENT')")
public class BulletinController {

    private final BulletinService bulletinService;
    private final BulletinPdfService bulletinPdfService;
    private final ProfilConnecteService profilConnecteService;

    public BulletinController(BulletinService bulletinService,
                              BulletinPdfService bulletinPdfService,
                              ProfilConnecteService profilConnecteService) {
        this.bulletinService = bulletinService;
        this.bulletinPdfService = bulletinPdfService;
        this.profilConnecteService = profilConnecteService;
    }

    @GetMapping("/admin/bulletins")
    @PreAuthorize("hasRole('ADMIN')")
    public String selectionAdmin(@RequestParam(required = false) String q,
                                 @RequestParam(defaultValue = "0") int page,
                                 @AuthenticationPrincipal ComptePrincipal compte,
                                 Model modele) {
        ListeBulletinsDto liste = bulletinService.listerPourAdmin(q, page);
        modele.addAttribute("titre", "Bulletins");
        modele.addAttribute("role", compte.getRole().name());
        modele.addAttribute("active", "bulletins");
        modele.addAttribute("filAriane", "Accueil / Bulletins");
        modele.addAttribute("recherche", "");
        modele.addAttribute("utilisateur", profilConnecteService.pour(compte));
        modele.addAttribute("liste", liste);
        return "bulletins/admin-selection";
    }

    @GetMapping("/parent/bulletins")
    @PreAuthorize("hasRole('PARENT')")
    public String selectionParent(@AuthenticationPrincipal ComptePrincipal compte, Model modele) {
        modele.addAttribute("titre", "Bulletins");
        modele.addAttribute("role", compte.getRole().name());
        modele.addAttribute("active", "bulletins");
        modele.addAttribute("filAriane", "Accueil / Bulletins");
        modele.addAttribute("recherche", "");
        modele.addAttribute("utilisateur", profilConnecteService.pour(compte));
        modele.addAttribute("enfants", bulletinService.enfantsDuParent(compte));
        return "bulletins/parent-selection";
    }

    @GetMapping("/eleve/bulletins")
    @PreAuthorize("hasRole('ELEVE')")
    public String bulletinEleve(@AuthenticationPrincipal ComptePrincipal compte, Model modele) {
        return afficherBulletin(bulletinService.bulletinEleveConnecte(compte), compte, modele);
    }

    @GetMapping({"/admin/bulletins/{eleveId}", "/parent/bulletins/{eleveId}", "/eleve/bulletins/{eleveId}"})
    public String bulletin(@PathVariable Long eleveId,
                           @AuthenticationPrincipal ComptePrincipal compte,
                           Model modele) {
        return afficherBulletin(bulletinService.bulletinPour(eleveId, compte), compte, modele);
    }

    @GetMapping({
            "/admin/bulletins/{eleveId}/impression",
            "/parent/bulletins/{eleveId}/impression",
            "/eleve/bulletins/{eleveId}/impression"
    })
    public String impression(@PathVariable Long eleveId,
                             @AuthenticationPrincipal ComptePrincipal compte,
                             Model modele) {
        BulletinDto bulletin = bulletinService.bulletinPour(eleveId, compte);
        modele.addAttribute("bulletin", bulletin);
        modele.addAttribute("impression", true);
        return "bulletins/document";
    }

    @GetMapping({
            "/admin/bulletins/{eleveId}/pdf",
            "/parent/bulletins/{eleveId}/pdf",
            "/eleve/bulletins/{eleveId}/pdf"
    })
    public ResponseEntity<byte[]> pdf(@PathVariable Long eleveId,
                                      @AuthenticationPrincipal ComptePrincipal compte) {
        BulletinDto bulletin = bulletinService.bulletinPour(eleveId, compte);
        byte[] contenu = bulletinPdfService.generer(bulletin);
        ContentDisposition disposition = ContentDisposition.attachment()
                .filename(bulletin.getNomFichierPdf(), StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .cacheControl(CacheControl.noStore())
                .contentType(MediaType.APPLICATION_PDF)
                .body(contenu);
    }

    private String afficherBulletin(BulletinDto bulletin, ComptePrincipal compte, Model modele) {
        String base = switch (compte.getRole()) {
            case ADMIN -> "/admin/bulletins";
            case PARENT -> "/parent/bulletins";
            case ELEVE -> "/eleve/bulletins";
            default -> throw new AccesRefuseException("Accès refusé.");
        };

        modele.addAttribute("titre", "Bulletin scolaire");
        modele.addAttribute("role", compte.getRole().name());
        modele.addAttribute("active", "bulletins");
        modele.addAttribute("filAriane", "Accueil / Bulletins");
        modele.addAttribute("recherche", "");
        modele.addAttribute("utilisateur", profilConnecteService.pour(compte));
        modele.addAttribute("bulletin", bulletin);
        modele.addAttribute("urlPdf", base + "/" + bulletin.getEleveId() + "/pdf");
        modele.addAttribute("urlImpression", base + "/" + bulletin.getEleveId() + "/impression");
        return "bulletins/bulletin";
    }
}
