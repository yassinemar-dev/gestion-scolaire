package com.gestionscolaire.controller;

import com.gestionscolaire.config.SecurityConfig;
import com.gestionscolaire.dto.AlerteDashboardDto;
import com.gestionscolaire.dto.BulletinDto;
import com.gestionscolaire.dto.CoursJourDto;
import com.gestionscolaire.dto.DerniereNoteDto;
import com.gestionscolaire.dto.EffectifNiveauDto;
import com.gestionscolaire.dto.EnfantDashboardDto;
import com.gestionscolaire.dto.InscriptionsPageDto;
import com.gestionscolaire.dto.InscriptionRecenteDto;
import com.gestionscolaire.dto.ListeBulletinsDto;
import com.gestionscolaire.dto.ListeElevesDto;
import com.gestionscolaire.dto.NotesPageDto;
import com.gestionscolaire.dto.ProgressionClasseDto;
import com.gestionscolaire.dto.ResultatEnregistrementEleve;
import com.gestionscolaire.dto.ResultatInscriptionDto;
import com.gestionscolaire.dto.SeanceJourDto;
import com.gestionscolaire.dto.SelectionBulletinDto;
import com.gestionscolaire.dto.TableauBordAdminDto;
import com.gestionscolaire.dto.TableauBordEleveDto;
import com.gestionscolaire.dto.TableauBordEnseignantDto;
import com.gestionscolaire.dto.TableauBordParentDto;
import com.gestionscolaire.dto.UtilisateurConnecteDto;
import com.gestionscolaire.entity.Role;
import com.gestionscolaire.entity.StatutInscription;
import com.gestionscolaire.exception.AccesRefuseException;
import com.gestionscolaire.exception.RegleMetierException;
import com.gestionscolaire.service.BulletinPdfService;
import com.gestionscolaire.service.BulletinService;
import com.gestionscolaire.service.ComptePrincipal;
import com.gestionscolaire.service.DashboardAdminService;
import com.gestionscolaire.service.DashboardEleveService;
import com.gestionscolaire.service.DashboardEnseignantService;
import com.gestionscolaire.service.DashboardParentService;
import com.gestionscolaire.service.EleveService;
import com.gestionscolaire.service.InscriptionService;
import com.gestionscolaire.service.ProfilConnecteService;
import com.gestionscolaire.service.SaisieNotesService;
import jakarta.servlet.RequestDispatcher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

import static com.gestionscolaire.support.TestFixtures.compte;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(controllers = {
        ConnexionController.class,
        TableauDeBordController.class,
        EleveController.class,
        InscriptionController.class,
        SaisieNotesController.class,
        BulletinController.class,
        ErreurController.class
})
@Import(SecurityConfig.class)
@AutoConfigureMockMvc
@ActiveProfiles("test")
class WebEtSecuriteTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProfilConnecteService profilConnecteService;
    @MockitoBean
    private EleveService eleveService;
    @MockitoBean
    private InscriptionService inscriptionService;
    @MockitoBean
    private SaisieNotesService saisieNotesService;
    @MockitoBean
    private BulletinService bulletinService;
    @MockitoBean
    private BulletinPdfService bulletinPdfService;
    @MockitoBean
    private DashboardAdminService dashboardAdminService;
    @MockitoBean
    private DashboardEnseignantService dashboardEnseignantService;
    @MockitoBean
    private DashboardEleveService dashboardEleveService;
    @MockitoBean
    private DashboardParentService dashboardParentService;

    private final ComptePrincipal admin = compte(10L, Role.ADMIN);
    private final ComptePrincipal enseignant = compte(2L, Role.ENSEIGNANT);
    private final ComptePrincipal eleve = compte(3L, Role.ELEVE);
    private final ComptePrincipal parent = compte(4L, Role.PARENT);

    @BeforeEach
    void initialiser() {
        lenient().when(profilConnecteService.pour(any())).thenReturn(new UtilisateurConnecteDto(
                "NC", "Nadia Chraibi", "Administratrice", "sarcelle"));
        lenient().when(dashboardAdminService.charger()).thenReturn(tableauBordDto());
        lenient().when(dashboardEnseignantService.charger(any())).thenReturn(tableauBordEnseignantDto());
        lenient().when(dashboardEleveService.charger(any())).thenReturn(tableauBordEleveDto());
        lenient().when(dashboardParentService.charger(any())).thenReturn(tableauBordParentDto());
    }

    private TableauBordAdminDto tableauBordDto() {
        return new TableauBordAdminDto(
                "Vue d'ensemble de l'établissement · Semestre 1 2026-2027",
                "2026-2027",
                1248L, "1 248",
                "+36 par rapport à 2025-2026", "hausse",
                74L, "74", "Stable",
                38L, "38", "6 niveaux",
                41L, "41", "3,3 % des élèves",
                List.of(
                        new EffectifNiveauDto("1AC", 210L, "210", 93, false),
                        new EffectifNiveauDto("3AC", 198L, "198", 88, true)),
                List.of(
                        new AlerteDashboardDto("attention", "À traiter",
                                "12 notes manquantes en Physique-Chimie, 2AC-1"),
                        new AlerteDashboardDto("danger", "Urgent", "3 dossiers sans parent associé"),
                        new AlerteDashboardDto("neutre", "Info",
                                "Clôture de la saisie des notes le 23 janvier")),
                List.of(
                        new InscriptionRecenteDto(5L, "El Amrani", "Salma", "R138204419", "3AC-2",
                                "2026-2027", LocalDate.of(2026, 12, 14), StatutInscription.VALIDEE),
                        new InscriptionRecenteDto(8L, "Lahlou", "Anas", "R131448902", "TC-3",
                                "2026-2027", LocalDate.of(2026, 12, 11), StatutInscription.INCOMPLET))
        );
    }

    private TableauBordEnseignantDto tableauBordEnseignantDto() {
        return new TableauBordEnseignantDto(
                "Lundi 14 décembre 2026 · Mathématiques",
                4L, "4", "3AC-2, 2AC-1, 2AC-3, TC-3",
                128L, "128",
                3L, "3", "Devoir n°2 en cours", "baisse",
                "12,3", "Stable vs devoir n°1", "stable",
                "3 séances",
                List.of(
                        new SeanceJourDto(1L, "08:30–09:30", "3AC-2", "Salle 12"),
                        new SeanceJourDto(2L, "10:30–12:30", "2AC-1", "Salle 07"),
                        new SeanceJourDto(3L, "14:30–15:30", "TC-3", "Salle 21")),
                "Saisie des notes – Devoir n°2",
                "/enseignant/notes?classe=15&matiere=1&evaluation=254",
                List.of(
                        new ProgressionClasseDto(15L, "3AC-2", 1L, "Mathématiques", 254L, 24, 32, 75, "encours"),
                        new ProgressionClasseDto(7L, "2AC-1", 1L, "Mathématiques", 110L, 34, 34, 100, "termine"),
                        new ProgressionClasseDto(9L, "2AC-3", 1L, "Mathématiques", 146L, 13, 33, 39, "faible"),
                        new ProgressionClasseDto(22L, "TC-3", 1L, "Mathématiques", 380L, 0, 29, 0, "vide"))
        );
    }

    private TableauBordEleveDto tableauBordEleveDto() {
        return new TableauBordEleveDto(
                "3AC-2 · Massar R132056718",
                "14,31", "Semestre 1",
                "4e / 32", "▲ 2 places", "hausse",
                "2", "demi-journées, dont 1 justifiée",
                "Physique-Chimie", "mardi 15 décembre",
                List.of(
                        new DerniereNoteDto("Mathématiques", "Devoir n°2", "10 déc.", "16", "succes"),
                        new DerniereNoteDto("Physique-Chimie", "Devoir n°2", "9 déc.", "15", "succes"),
                        new DerniereNoteDto("Français", "Devoir n°2", "8 déc.", "13,5", "attention"),
                        new DerniereNoteDto("Histoire-Géographie", "Contrôle", "7 déc.", "9,5", "danger")),
                List.of(
                        new CoursJourDto("08:30", "Mathématiques", "Salle 12"),
                        new CoursJourDto("09:30", "Français", "Salle 12"),
                        new CoursJourDto("10:30", "Anglais", "Salle 05"),
                        new CoursJourDto("14:30", "Sciences de la vie et de la Terre", "Labo 2"))
        );
    }

    private TableauBordParentDto tableauBordParentDto() {
        return new TableauBordParentDto(
                "Suivi de vos enfants · Semestre 1",
                List.of(
                        new EnfantDashboardDto(1L, "Benali", "Lina", "LB", "vert",
                                "3AC-2", "Collège", "14,31", "4e / 32", 2L, 1L, 1L),
                        new EnfantDashboardDto(11L, "Benali", "Adam", "AB", "sarcelle",
                                "1AC-1", "Collège", "13,20", "12e / 35", 1L, 0L, 1L)),
                "Lina",
                "/parent/bulletins/1",
                List.of(
                        new DerniereNoteDto("Mathématiques", "Devoir n°2", "10 déc.", "16", "succes"),
                        new DerniereNoteDto("Physique-Chimie", "Devoir n°2", "9 déc.", "15", "succes"),
                        new DerniereNoteDto("Français", "Devoir n°2", "8 déc.", "13,5", "attention"))
        );
    }

    private BulletinDto bulletinDto() {
        return new BulletinDto(1L, "Benali", "Lina", "R132056718", "3AC-2", 32,
                "2026-2027", 1, List.of(), "14,31", "12,00", "4e / 32", "2 demi-journées",
                "Tableau d'honneur", "succes", false,
                "bulletin-3AC-2-Lina-Benali-2026-2027-S1.pdf");
    }

    private NotesPageDto notesPage(boolean contientErreurs, boolean enregistrementEffectue) {
        return new NotesPageDto(List.of(), List.of(), List.of(), 15L, 1L, 254L,
                "3AC-2", "Mathématiques", "Devoir n°2 – S1", "2", List.of(),
                0, 0, null, contientErreurs, enregistrementEffectue);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "/admin", "/admin/eleves", "/admin/inscriptions", "/admin/bulletins",
            "/enseignant", "/enseignant/notes",
            "/eleve", "/eleve/bulletins",
            "/parent", "/parent/bulletins"
    })
    void un_anonyme_est_redirige_vers_la_connexion(String url) throws Exception {
        mockMvc.perform(get(url))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    void la_page_de_connexion_est_accessible_sans_authentification() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(view().name("auth/connexion"))
                .andExpect(model().attribute("modeDemo", false))
                .andExpect(model().attribute("emailDemo", ""));
    }

    @Test
    void les_en_tetes_de_securite_http_sont_presents_sur_les_pages() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Security-Policy",
                        org.hamcrest.Matchers.containsString("default-src 'self'")))
                .andExpect(header().string("Content-Security-Policy",
                        org.hamcrest.Matchers.containsString("frame-ancestors 'none'")))
                .andExpect(header().string("Content-Security-Policy",
                        org.hamcrest.Matchers.containsString("script-src 'self'")))
                .andExpect(header().string("Referrer-Policy", "no-referrer"))
                .andExpect(header().string("Permissions-Policy",
                        "camera=(), microphone=(), geolocation=()"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("X-Frame-Options", "DENY"))
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL,
                        org.hamcrest.Matchers.containsString("no-store")));

        mockMvc.perform(get("/admin").with(user(admin)))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Security-Policy",
                        org.hamcrest.Matchers.containsString("img-src 'self' data:")))
                .andExpect(header().string("Referrer-Policy", "no-referrer"))
                .andExpect(header().string("X-Frame-Options", "DENY"));
    }

    @Test
    void l_accueil_anonyme_redirige_vers_la_connexion() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @ParameterizedTest
    @CsvSource({
            "403,error/403,Accès refusé",
            "404,error/404,Page introuvable",
            "500,error/500,Erreur interne"
    })
    void les_pages_d_erreur_sont_propres_sans_details_techniques(int statut, String vue, String titre) throws Exception {
        mockMvc.perform(get("/error")
                        .requestAttr(RequestDispatcher.ERROR_STATUS_CODE, statut)
                        .requestAttr(RequestDispatcher.ERROR_REQUEST_URI, "/une/url/interne")
                        .requestAttr(RequestDispatcher.ERROR_MESSAGE, "Exception technique confidentielle"))
                .andExpect(status().is(statut))
                .andExpect(view().name(vue))
                .andExpect(content().string(org.hamcrest.Matchers.containsString(titre)))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Lycée Ibn Khaldoun")))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("Exception technique"))))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("/une/url/interne"))))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("timestamp"))))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("Whitelabel"))));
    }

    @Test
    void l_acces_direct_a_error_renvoie_une_page_500_propre() throws Exception {
        mockMvc.perform(get("/error"))
                .andExpect(status().isInternalServerError())
                .andExpect(view().name("error/500"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Erreur interne")))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("trace"))));
    }

    static Stream<Arguments> accueilsParRole() {
        return Stream.of(
                Arguments.of(Role.ADMIN, "/admin"),
                Arguments.of(Role.ENSEIGNANT, "/enseignant"),
                Arguments.of(Role.ELEVE, "/eleve"),
                Arguments.of(Role.PARENT, "/parent"));
    }

    @ParameterizedTest
    @MethodSource("accueilsParRole")
    void la_racine_redirige_chaque_role_vers_son_espace(Role role, String accueilAttendu) throws Exception {
        mockMvc.perform(get("/").with(user(compte(20L, role))))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl(accueilAttendu));
    }

    static Stream<Arguments> pagesParRole() {
        return Stream.of(
                Arguments.of(Role.ADMIN, "/admin"),
                Arguments.of(Role.ENSEIGNANT, "/enseignant"),
                Arguments.of(Role.ELEVE, "/eleve"),
                Arguments.of(Role.PARENT, "/parent"));
    }

    @ParameterizedTest
    @MethodSource("pagesParRole")
    void chaque_role_accede_a_son_espace_et_est_refuse_sur_les_autres(Role role, String urlAutorisee) throws Exception {
        String vueAttendue = switch (role) {
            case ADMIN -> "admin/tableau-de-bord";
            case ENSEIGNANT -> "enseignant/tableau-de-bord";
            case ELEVE -> "eleve/tableau-de-bord";
            case PARENT -> "parent/tableau-de-bord";
        };
        mockMvc.perform(get(urlAutorisee).with(user(compte(21L, role))))
                .andExpect(status().isOk())
                .andExpect(view().name(vueAttendue))
                .andExpect(model().attribute("role", role.name()));

        for (Arguments autre : pagesParRole().toList()) {
            String url = autre.get()[1].toString();
            if (!url.equals(urlAutorisee)) {
                mockMvc.perform(get(url).with(user(compte(21L, role))))
                        .andExpect(status().isForbidden());
            }
        }
    }

    @Test
    void l_admin_consulte_le_tableau_de_bord_avec_indicateurs_alertes_et_liens() throws Exception {
        mockMvc.perform(get("/admin").with(user(admin)))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/tableau-de-bord"))
                .andExpect(model().attributeExists("tableauBord"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Semestre 1 2026-2027")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("1 248")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("+36 par rapport à 2025-2026")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("3,3 % des élèves")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Effectifs par niveau")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("height:88%")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("graphique__barre--accentuee")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString(
                        "12 notes manquantes en Physique-Chimie, 2AC-1")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("3 dossiers sans parent associé")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString(
                        "Clôture de la saisie des notes le 23 janvier")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Dernières inscriptions")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Salma El Amrani")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Dossier incomplet")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("href=\"/admin/eleves\"")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("+ Nouvelle inscription")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Tout voir")));
    }

    @Test
    void le_tableau_de_bord_masque_la_comparaison_sans_effectif_precedent_et_les_listes_vides() throws Exception {
        when(dashboardAdminService.charger()).thenReturn(new TableauBordAdminDto(
                "Vue d'ensemble de l'établissement · Semestre 1 2026-2027",
                "2026-2027", 0L, "0", null, null,
                0L, "0", "Aucun enseignant",
                0L, "0", "0 niveau",
                0L, "0", "0,0 % des élèves",
                List.of(), List.of(), List.of()));

        mockMvc.perform(get("/admin").with(user(admin)))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/tableau-de-bord"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Aucune alerte à signaler.")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Aucun effectif à afficher.")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Aucune inscription récente.")))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("par rapport à"))));
    }

    @Test
    void l_enseignant_consulte_son_tableau_de_bord_avec_ses_classes_et_sa_progression() throws Exception {
        var resultat = mockMvc.perform(get("/enseignant").with(user(enseignant)))
                .andExpect(status().isOk())
                .andExpect(view().name("enseignant/tableau-de-bord"))
                .andExpect(model().attribute("salutation", "Bonjour " + enseignant.getPrenom()))
                .andExpect(model().attributeExists("tableauBord"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Évaluations à saisir")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Devoir n°2 en cours")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("12,3")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Stable vs devoir n°1")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Emploi du temps du jour")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("3 séances")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("08:30–09:30")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Salle 12")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Saisie des notes – Devoir n°2")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("34/34")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("24/32")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("width:75%")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Saisir")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("evaluation=254")))
                .andReturn();
        TableauBordEnseignantDto tableau = (TableauBordEnseignantDto) resultat.getModelAndView()
                .getModel().get("tableauBord");
        assertThat(tableau.getUrlSaisir())
                .isEqualTo("/enseignant/notes?classe=15&matiere=1&evaluation=254");
    }

    @Test
    void le_tableau_de_bord_enseignant_affiche_les_etats_vides() throws Exception {
        when(dashboardEnseignantService.charger(any())).thenReturn(new TableauBordEnseignantDto(
                "Lundi 14 décembre 2026", 0L, "0", "", 0L, "0", 0L, "0",
                "Toutes les notes sont saisies", "stable", "–", null, null,
                "0 séance", List.of(), "Saisie des notes", null, List.of()));

        mockMvc.perform(get("/enseignant").with(user(enseignant)))
                .andExpect(status().isOk())
                .andExpect(view().name("enseignant/tableau-de-bord"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Toutes les notes sont saisies")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Aucune séance aujourd'hui.")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString(
                        "Aucune évaluation à afficher.")))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString(">Saisir<"))));
    }

    @Test
    void l_eleve_consulte_son_tableau_de_bord_et_son_lien_bulletin() throws Exception {
        when(profilConnecteService.pour(eleve)).thenReturn(new UtilisateurConnecteDto(
                "LB", "Lina Benali", "Élève · 3AC-2", "orange"));

        var resultat = mockMvc.perform(get("/eleve").with(user(eleve)))
                .andExpect(status().isOk())
                .andExpect(view().name("eleve/tableau-de-bord"))
                .andExpect(model().attribute("salutation", "Bonjour " + eleve.getPrenom()))
                .andExpect(model().attributeExists("tableauBord"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Élève · 3AC-2")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString(">LB<")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString(
                        "3AC-2 · Massar R132056718")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("14,31")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Semestre 1")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("4e / 32")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("▲ 2 places")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString(
                        "demi-journées, dont 1 justifiée")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Physique-Chimie")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("mardi 15 décembre")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Dernières notes")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Mathématiques")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Devoir n°2")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("note-pill--danger")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Aujourd'hui")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("08:30")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString(
                        "Mathématiques · Salle 12")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString(
                        "Sciences de la vie et de la Terre · Labo 2")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Voir mon bulletin")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("href=\"/eleve/bulletins\"")))
                .andReturn();
        assertThat(resultat.getModelAndView().getModel().get("tableauBord"))
                .isInstanceOf(TableauBordEleveDto.class);
    }

    @Test
    void le_tableau_de_bord_eleve_affiche_les_etats_vides_et_masque_l_evolution() throws Exception {
        when(dashboardEleveService.charger(any())).thenReturn(new TableauBordEleveDto(
                "3AC-2 · Massar R132056718", "–", "Semestre 1", "– / 32", null, null,
                "0", "Aucune absence", "–", "Aucun devoir à venir", List.of(), List.of()));

        mockMvc.perform(get("/eleve").with(user(eleve)))
                .andExpect(status().isOk())
                .andExpect(view().name("eleve/tableau-de-bord"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Aucune note pour le moment.")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Aucun cours aujourd'hui.")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Aucun devoir à venir")))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("▲"))))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("note-pill--"))));
    }

    @Test
    void le_parent_consulte_le_tableau_de_bord_de_ses_enfants_et_les_bulletins() throws Exception {
        when(profilConnecteService.pour(parent)).thenReturn(new UtilisateurConnecteDto(
                "KB", "Khalid Benali", "Parent", "bleu"));

        var resultat = mockMvc.perform(get("/parent").with(user(parent)))
                .andExpect(status().isOk())
                .andExpect(view().name("parent/tableau-de-bord"))
                .andExpect(model().attribute("salutation", "Bonjour M. " + parent.getNom()))
                .andExpect(model().attributeExists("tableauBord"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Suivi de vos enfants · Semestre 1")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString(">KB<")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Parent")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Lina Benali")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("3AC-2")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Collège")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("14,31 / 20")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Rang 4e sur 32")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Adam Benali")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("1AC-1")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("13,20 / 20")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("1 absence non justifiée")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Dernières notes de Lina")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("10 déc.")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Ouvrir le bulletin")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString(
                        "href=\"/parent/bulletins/1\"")))
                .andReturn();
        assertThat(resultat.getModelAndView().getModel().get("tableauBord"))
                .isInstanceOf(TableauBordParentDto.class);
    }

    @Test
    void le_tableau_de_bord_parent_sans_enfant_affiche_un_message_vide() throws Exception {
        when(dashboardParentService.charger(any())).thenReturn(new TableauBordParentDto(
                "Suivi de vos enfants · Semestre 1", List.of(), null, null, List.of()));

        mockMvc.perform(get("/parent").with(user(parent)))
                .andExpect(status().isOk())
                .andExpect(view().name("parent/tableau-de-bord"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString(
                        "Aucun enfant rattaché à votre compte.")))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("Ouvrir le bulletin"))))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("Dernières notes"))));
    }

    static Stream<Arguments> accesInterdits() {
        return Stream.of(
                Arguments.of(Role.ENSEIGNANT, "/admin/eleves"),
                Arguments.of(Role.ENSEIGNANT, "/admin/inscriptions"),
                Arguments.of(Role.ENSEIGNANT, "/admin/bulletins"),
                Arguments.of(Role.ENSEIGNANT, "/eleve/bulletins"),
                Arguments.of(Role.ENSEIGNANT, "/parent/bulletins"),
                Arguments.of(Role.ADMIN, "/enseignant/notes"),
                Arguments.of(Role.ADMIN, "/eleve/bulletins"),
                Arguments.of(Role.ADMIN, "/parent/bulletins"),
                Arguments.of(Role.ELEVE, "/admin/eleves"),
                Arguments.of(Role.ELEVE, "/enseignant/notes"),
                Arguments.of(Role.ELEVE, "/parent/bulletins"),
                Arguments.of(Role.PARENT, "/admin/bulletins"),
                Arguments.of(Role.PARENT, "/enseignant/notes"),
                Arguments.of(Role.PARENT, "/eleve/bulletins"));
    }

    @ParameterizedTest
    @MethodSource("accesInterdits")
    void les_roles_non_autorises_recoivent_403(Role role, String url) throws Exception {
        mockMvc.perform(get(url).with(user(compte(22L, role))))
                .andExpect(status().isForbidden());
    }

    @Test
    void le_csrf_est_obligatoire_sur_les_formulaires_et_la_deconnexion() throws Exception {
        mockMvc.perform(post("/admin/inscriptions").with(user(admin))
                        .param("eleveId", "1").param("classeId", "15").param("anneeId", "1"))
                .andExpect(status().isForbidden());
        verify(inscriptionService, never()).inscrire(any(), any(), any());

        mockMvc.perform(post("/enseignant/notes").with(user(enseignant))
                        .param("classe", "15").param("matiere", "1").param("evaluation", "254"))
                .andExpect(status().isForbidden());
        verify(saisieNotesService, never()).enregistrer(any(), any(), any(), anyMap(), any());
    }

    @Test
    void la_deconnexion_exige_le_csrf_puis_redirige_vers_login() throws Exception {
        mockMvc.perform(post("/deconnexion").with(user(admin)))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/deconnexion").with(user(admin)).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    void l_admin_consulte_la_liste_des_eleves_et_exporte_le_csv() throws Exception {
        ListeElevesDto liste = new ListeElevesDto(List.of(), List.of(), List.of(), List.of(),
                null, null, null, 0, 0, 0, 0, "2026-2027");
        when(eleveService.listerEleves(null, null, null, 0)).thenReturn(liste);
        when(eleveService.exporterCsv(null, null, null)).thenReturn("nom;prénom\r\n".getBytes(StandardCharsets.UTF_8));

        mockMvc.perform(get("/admin/eleves").with(user(admin)))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/eleves/liste"))
                .andExpect(model().attribute("liste", liste))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Élèves")));

        mockMvc.perform(get("/admin/eleves/export").with(user(admin)))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION,
                        org.hamcrest.Matchers.containsString("eleves.csv")))
                .andExpect(content().contentTypeCompatibleWith(new MediaType("text", "csv", StandardCharsets.UTF_8)));
    }

    @Test
    void l_admin_ouvre_le_formulaire_et_la_validation_web_refuse_un_eleve_incomplet() throws Exception {
        when(eleveService.classesDisponibles()).thenReturn(List.of());
        when(eleveService.niveauxDisponibles()).thenReturn(List.of("1AC", "2AC", "3AC", "TC", "1BAC", "2BAC"));
        when(eleveService.preparerNouvelEleve()).thenReturn(new com.gestionscolaire.dto.EleveFormulaireDto());
        when(eleveService.nomParentExistant(any())).thenReturn(Optional.empty());

        mockMvc.perform(get("/admin/eleves/nouveau").with(user(admin)))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/eleves/formulaire"));

        mockMvc.perform(post("/admin/eleves").with(user(admin)).with(csrf())
                        .param("nom", "").param("prenom", "").param("dateNaissance", "2011-02-31")
                        .param("codeMassar", "INVALIDE").param("sexe", "X").param("niveau", "3AC")
                        .param("parentNomComplet", "").param("parentEmail", "pas-un-email"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/eleves/formulaire"))
                .andExpect(model().attributeHasFieldErrors("formulaire", "nom", "prenom",
                        "dateNaissance", "codeMassar", "sexe", "classeId", "parentNomComplet", "parentEmail"));
        verify(eleveService, never()).ajouterEleve(any());
    }

    @Test
    void l_admin_ajoute_un_eleve_valide_et_est_redirige_avec_un_message() throws Exception {
        when(eleveService.ajouterEleve(any())).thenReturn(new ResultatEnregistrementEleve(99L, "R123456789", null));

        mockMvc.perform(post("/admin/eleves").with(user(admin)).with(csrf())
                        .param("nom", "Test").param("prenom", "Nouveau")
                        .param("dateNaissance", "12/05/2011").param("codeMassar", "R123456789")
                        .param("sexe", "MASCULIN").param("niveau", "3AC").param("classeId", "15")
                        .param("parentNomComplet", "Parent Test").param("parentEmail", "parent.test@example.ma"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/eleves?q=R123456789"))
                .andExpect(flash().attribute("succes", org.hamcrest.Matchers.containsString("Nouveau Test")));
    }

    @Test
    void l_admin_inscrit_un_eleve_et_une_erreur_metier_reste_sur_la_page() throws Exception {
        InscriptionsPageDto page = new InscriptionsPageDto(List.of(), List.of(), List.of(), List.of(),
                null, null, null);
        when(inscriptionService.preparerPage(null, null, null)).thenReturn(page);
        when(inscriptionService.inscrire(1L, 15L, 1L))
                .thenReturn(new ResultatInscriptionDto("Lina Benali", "3AC-2", "2026-2027", true));

        mockMvc.perform(get("/admin/inscriptions").with(user(admin)))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/inscriptions/index"))
                .andExpect(model().attribute("inscriptionsPage", page));

        mockMvc.perform(post("/admin/inscriptions").with(user(admin)).with(csrf())
                        .param("eleveId", "1").param("classeId", "15").param("anneeId", "1"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/inscriptions?annee=1"))
                .andExpect(flash().attribute("succes",
                        "L'inscription de Lina Benali a été créée et validée en 3AC-2 (2026-2027)."));

        when(inscriptionService.inscrire(1L, 15L, 1L))
                .thenThrow(new RegleMetierException("eleveId", "Cet élève est déjà inscrit."));
        when(inscriptionService.preparerPage(1L, 1L, 15L)).thenReturn(page);

        mockMvc.perform(post("/admin/inscriptions").with(user(admin)).with(csrf())
                        .param("eleveId", "1").param("classeId", "15").param("anneeId", "1"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/inscriptions/index"))
                .andExpect(model().attribute("erreur", "Cet élève est déjà inscrit."));
    }

    @Test
    void l_enseignant_et_l_admin_ouvrent_la_saisie_des_notes() throws Exception {
        when(saisieNotesService.preparerPage(15L, 1L, 254L, enseignant)).thenReturn(notesPage(false, false));
        when(saisieNotesService.preparerPage(15L, 1L, 254L, admin)).thenReturn(notesPage(false, false));

        mockMvc.perform(get("/enseignant/notes").with(user(enseignant))
                        .param("classe", "15").param("matiere", "1").param("evaluation", "254"))
                .andExpect(status().isOk())
                .andExpect(view().name("notes/saisie"))
                .andExpect(model().attribute("actionNotes", "/enseignant/notes"))
                .andExpect(model().attribute("role", "ENSEIGNANT"));

        mockMvc.perform(get("/admin/notes").with(user(admin))
                        .param("classe", "15").param("matiere", "1").param("evaluation", "254"))
                .andExpect(status().isOk())
                .andExpect(view().name("notes/saisie"))
                .andExpect(model().attribute("actionNotes", "/admin/notes"))
                .andExpect(model().attribute("role", "ADMIN"));
    }

    @Test
    void l_enseignant_enregistre_les_notes_et_seules_les_notes_sont_transmises() throws Exception {
        NotesPageDto resultat = notesPage(false, true);
        when(saisieNotesService.enregistrer(eq(15L), eq(1L), eq(254L), anyMap(), eq(enseignant)))
                .thenReturn(resultat);

        mockMvc.perform(post("/enseignant/notes").with(user(enseignant)).with(csrf())
                        .param("classe", "15").param("matiere", "1").param("evaluation", "254")
                        .param("note_101", "12,5").param("note_102", "")
                        .param("parametre_ignore", "valeur"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/enseignant/notes?classe=15&matiere=1&evaluation=254"))
                .andExpect(flash().attribute("succes",
                        "Notes enregistrées pour 3AC-2 – Devoir n°2 – S1."));

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Map<String, String>> capteur = ArgumentCaptor.forClass(Map.class);
        verify(saisieNotesService).enregistrer(eq(15L), eq(1L), eq(254L), capteur.capture(), eq(enseignant));
        assertThat(capteur.getValue()).containsExactlyInAnyOrderEntriesOf(Map.of("101", "12,5", "102", ""));
    }

    @Test
    void une_saisie_invalide_reste_sur_la_page_sans_redirection() throws Exception {
        NotesPageDto resultat = notesPage(true, false);
        when(saisieNotesService.enregistrer(eq(15L), eq(1L), eq(254L), anyMap(), eq(enseignant)))
                .thenReturn(resultat);

        mockMvc.perform(post("/enseignant/notes").with(user(enseignant)).with(csrf())
                        .param("classe", "15").param("matiere", "1").param("evaluation", "254")
                        .param("note_101", "20,5"))
                .andExpect(status().isOk())
                .andExpect(view().name("notes/saisie"))
                .andExpect(model().attribute("notesPage", resultat));
    }

    @Test
    void l_eleve_consulte_son_bulletin_et_ses_liens_pdf_impression() throws Exception {
        BulletinDto bulletin = bulletinDto();
        when(bulletinService.bulletinEleveConnecte(eleve)).thenReturn(bulletin);

        mockMvc.perform(get("/eleve/bulletins").with(user(eleve)))
                .andExpect(status().isOk())
                .andExpect(view().name("bulletins/bulletin"))
                .andExpect(model().attribute("bulletin", bulletin))
                .andExpect(model().attribute("urlPdf", "/eleve/bulletins/1/pdf"))
                .andExpect(model().attribute("urlImpression", "/eleve/bulletins/1/impression"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("14,31")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("4e / 32")));
    }

    @Test
    void l_admin_consulte_la_selection_les_bulletins_et_telecharge_le_pdf() throws Exception {
        ListeBulletinsDto liste = new ListeBulletinsDto(
                List.of(new SelectionBulletinDto(1L, "Benali", "Lina", "R132056718", "3AC-2")),
                List.of(), null, 0, 1, 1);
        when(bulletinService.listerPourAdmin(null, 0)).thenReturn(liste);
        BulletinDto bulletin = bulletinDto();
        when(bulletinService.bulletinPour(1L, admin)).thenReturn(bulletin);
        byte[] pdf = "%PDF-1.7 contenu test".getBytes(StandardCharsets.ISO_8859_1);
        when(bulletinPdfService.generer(bulletin)).thenReturn(pdf);

        mockMvc.perform(get("/admin/bulletins").with(user(admin)))
                .andExpect(status().isOk())
                .andExpect(view().name("bulletins/admin-selection"))
                .andExpect(model().attribute("liste", liste))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Lina Benali")));

        mockMvc.perform(get("/admin/bulletins/1").with(user(admin)))
                .andExpect(status().isOk())
                .andExpect(view().name("bulletins/bulletin"))
                .andExpect(model().attribute("urlPdf", "/admin/bulletins/1/pdf"));

        mockMvc.perform(get("/admin/bulletins/1/pdf").with(user(admin)))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(content().bytes(pdf))
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION,
                        org.hamcrest.Matchers.containsString("bulletin-3AC-2-Lina-Benali-2026-2027-S1.pdf")))
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, org.hamcrest.Matchers.containsString("no-store")));
    }

    @Test
    void le_parent_voit_ses_enfants_et_la_page_d_impression_est_autonome() throws Exception {
        List<SelectionBulletinDto> enfants = List.of(
                new SelectionBulletinDto(1L, "Benali", "Lina", "R132056718", "3AC-2"),
                new SelectionBulletinDto(11L, "Benali", "Adam", "R722601748", "1AC-1"));
        when(bulletinService.enfantsDuParent(parent)).thenReturn(enfants);
        when(bulletinService.bulletinPour(1L, parent)).thenReturn(bulletinDto());

        mockMvc.perform(get("/parent/bulletins").with(user(parent)))
                .andExpect(status().isOk())
                .andExpect(view().name("bulletins/parent-selection"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Lina Benali")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Adam Benali")));

        mockMvc.perform(get("/parent/bulletins/1/impression").with(user(parent)))
                .andExpect(status().isOk())
                .andExpect(view().name("bulletins/document"))
                .andExpect(model().attribute("impression", true))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("data-impression-bulletin")))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("app-sidebar"))));
    }

    @Test
    void un_bulletin_interdit_renvoie_403_meme_sur_le_pdf() throws Exception {
        when(bulletinService.bulletinPour(2L, eleve))
                .thenThrow(new AccesRefuseException("Vous ne pouvez consulter que votre bulletin."));
        when(bulletinService.bulletinPour(2L, parent))
                .thenThrow(new AccesRefuseException("Cet élève n'est pas rattaché à votre compte parent."));

        mockMvc.perform(get("/eleve/bulletins/2").with(user(eleve)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/parent/bulletins/2/pdf").with(user(parent)))
                .andExpect(status().isForbidden());
        verify(bulletinPdfService, never()).generer(any());
    }
}
