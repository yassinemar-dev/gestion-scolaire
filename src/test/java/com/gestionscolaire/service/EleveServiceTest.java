package com.gestionscolaire.service;

import com.gestionscolaire.dto.EleveFormulaireDto;
import com.gestionscolaire.dto.ResultatEnregistrementEleve;
import com.gestionscolaire.entity.AnneeScolaire;
import com.gestionscolaire.entity.Classe;
import com.gestionscolaire.entity.Eleve;
import com.gestionscolaire.entity.Inscription;
import com.gestionscolaire.entity.Parent;
import com.gestionscolaire.entity.Role;
import com.gestionscolaire.entity.StatutInscription;
import com.gestionscolaire.entity.Utilisateur;
import com.gestionscolaire.exception.RegleMetierException;
import com.gestionscolaire.mapper.EleveMapper;
import com.gestionscolaire.repository.AnneeScolaireRepository;
import com.gestionscolaire.repository.ClasseRepository;
import com.gestionscolaire.repository.EleveRepository;
import com.gestionscolaire.repository.InscriptionRepository;
import com.gestionscolaire.repository.NoteRepository;
import com.gestionscolaire.repository.ParentRepository;
import com.gestionscolaire.repository.UtilisateurRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static com.gestionscolaire.support.TestFixtures.annee;
import static com.gestionscolaire.support.TestFixtures.avecId;
import static com.gestionscolaire.support.TestFixtures.classe;
import static com.gestionscolaire.support.TestFixtures.eleve;
import static com.gestionscolaire.support.TestFixtures.inscription;
import static com.gestionscolaire.support.TestFixtures.parent;
import static com.gestionscolaire.support.TestFixtures.utilisateur;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EleveServiceTest {

    @Mock
    private InscriptionRepository inscriptionRepository;
    @Mock
    private ParentRepository parentRepository;
    @Mock
    private ClasseRepository classeRepository;
    @Mock
    private AnneeScolaireRepository anneeScolaireRepository;
    @Mock
    private EleveRepository eleveRepository;
    @Mock
    private UtilisateurRepository utilisateurRepository;
    @Mock
    private NoteRepository noteRepository;
    @Mock
    private EleveMapper eleveMapper;
    @Mock
    private CsvElevesService csvElevesService;

    private EleveService service;
    private AnneeScolaire annee;
    private Classe classe3ac2;
    private Eleve eleveExistant;
    private Parent parentExistant;

    @BeforeEach
    void initialiser() {
        annee = annee(1L);
        classe3ac2 = classe(15L, "3AC-2", "3AC", annee);
        eleveExistant = eleve(1L, "Benali", "Lina", "R132056718", utilisateur(3L, Role.ELEVE));
        parentExistant = parent(10L, "Khalid Benali", "parent.existant@example.ma",
                utilisateur(8L, Role.PARENT));
        service = new EleveService(inscriptionRepository, parentRepository, classeRepository,
                anneeScolaireRepository, eleveRepository, utilisateurRepository, noteRepository,
                eleveMapper, csvElevesService, "2026-12-14");

        lenient().when(anneeScolaireRepository.findByActiveTrue()).thenReturn(Optional.of(annee));
        lenient().when(classeRepository.findById(15L)).thenReturn(Optional.of(classe3ac2));
        lenient().when(eleveRepository.findByCodeMassarIgnoreCase(anyString())).thenReturn(Optional.empty());
        lenient().when(parentRepository.findByEmailIgnoreCase(anyString())).thenReturn(Optional.empty());
        lenient().when(utilisateurRepository.findByEmailIgnoreCase(anyString())).thenReturn(Optional.empty());
        lenient().when(utilisateurRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        lenient().when(eleveRepository.save(any())).thenAnswer(invocation -> {
            Eleve nouveau = invocation.getArgument(0);
            return avecId(nouveau, 99L);
        });
        lenient().when(parentRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        lenient().when(inscriptionRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    private EleveFormulaireDto formulaireValide() {
        EleveFormulaireDto formulaire = new EleveFormulaireDto();
        formulaire.setNom("Test");
        formulaire.setPrenom("Nouveau");
        formulaire.setDateNaissance("12/05/2011");
        formulaire.setCodeMassar("R123456789");
        formulaire.setSexe("MASCULIN");
        formulaire.setNiveau("3AC");
        formulaire.setClasseId(15L);
        formulaire.setParentNomComplet("Parent Test");
        formulaire.setParentEmail("parent.test@example.ma");
        return formulaire;
    }

    @Test
    void ajouter_cree_un_compte_eleve_inactif_le_parent_et_une_inscription_en_attente() {
        ResultatEnregistrementEleve resultat = service.ajouterEleve(formulaireValide());

        assertThat(resultat.eleveId()).isEqualTo(99L);
        assertThat(resultat.codeMassar()).isEqualTo("R123456789");
        assertThat(resultat.nomParentReutilise()).isNull();

        ArgumentCaptor<Utilisateur> utilisateurs = ArgumentCaptor.forClass(Utilisateur.class);
        verify(utilisateurRepository, times(2)).save(utilisateurs.capture());
        Utilisateur compteEleve = utilisateurs.getAllValues().get(0);
        Utilisateur compteParent = utilisateurs.getAllValues().get(1);
        assertThat(compteEleve.getRole()).isEqualTo(Role.ELEVE);
        assertThat(compteEleve.isActif()).isFalse();
        assertThat(compteEleve.getEmail()).isNull();
        assertThat(compteEleve.getMotDePasse()).isNull();
        assertThat(compteEleve.getNom()).isEqualTo("Test");
        assertThat(compteEleve.getPrenom()).isEqualTo("Nouveau");
        assertThat(compteParent.getRole()).isEqualTo(Role.PARENT);
        assertThat(compteParent.isActif()).isFalse();
        assertThat(compteParent.getNom()).isEqualTo("Test");
        assertThat(compteParent.getPrenom()).isEqualTo("Parent");

        ArgumentCaptor<Parent> parents = ArgumentCaptor.forClass(Parent.class);
        verify(parentRepository, org.mockito.Mockito.atLeastOnce()).save(parents.capture());
        Parent parentCree = parents.getAllValues().get(parents.getAllValues().size() - 1);
        assertThat(parentCree.getNomComplet()).isEqualTo("Parent Test");
        assertThat(parentCree.getEmail()).isEqualTo("parent.test@example.ma");
        assertThat(parentCree.getEleves()).extracting(Eleve::getCodeMassar).containsExactly("R123456789");

        ArgumentCaptor<Inscription> inscriptions = ArgumentCaptor.forClass(Inscription.class);
        verify(inscriptionRepository).save(inscriptions.capture());
        Inscription inscriptionCreee = inscriptions.getValue();
        assertThat(inscriptionCreee.getStatut()).isEqualTo(StatutInscription.EN_ATTENTE);
        assertThat(inscriptionCreee.getDateInscription()).isEqualTo(LocalDate.of(2026, 12, 14));
        assertThat(inscriptionCreee.getClasse()).isSameAs(classe3ac2);
        assertThat(inscriptionCreee.getAnneeScolaire()).isSameAs(annee);
        assertThat(inscriptionCreee.getEleve().getCodeMassar()).isEqualTo("R123456789");
    }

    @Test
    void ajouter_reutilise_un_parent_existant_sans_creer_de_compte_parent() {
        when(parentRepository.findByEmailIgnoreCase("parent.existant@example.ma"))
                .thenReturn(Optional.of(parentExistant));
        EleveFormulaireDto formulaire = formulaireValide();
        formulaire.setParentEmail("parent.existant@example.ma");
        formulaire.setParentNomComplet("Autre Nom");

        ResultatEnregistrementEleve resultat = service.ajouterEleve(formulaire);

        assertThat(resultat.nomParentReutilise()).isEqualTo("Khalid Benali");
        verify(utilisateurRepository, times(1)).save(any());
        assertThat(parentExistant.getEleves()).extracting(Eleve::getCodeMassar).containsExactly("R123456789");
        verify(parentRepository).save(parentExistant);
    }

    @Test
    void refuse_une_date_de_naissance_dans_le_futur_ou_le_jour_de_demo() {
        EleveFormulaireDto formulaire = formulaireValide();
        formulaire.setDateNaissance("15/12/2026");

        assertThatThrownBy(() -> service.ajouterEleve(formulaire))
                .isInstanceOf(RegleMetierException.class)
                .hasMessageContaining("dans le passé")
                .extracting(exception -> ((RegleMetierException) exception).getChamp())
                .isEqualTo("dateNaissance");

        formulaire.setDateNaissance("14/12/2026");
        assertThatThrownBy(() -> service.ajouterEleve(formulaire))
                .isInstanceOf(RegleMetierException.class)
                .hasMessageContaining("dans le passé");
        verify(eleveRepository, never()).save(any());
    }

    @Test
    void refuse_une_date_de_naissance_au_mauvais_format() {
        EleveFormulaireDto formulaire = formulaireValide();
        formulaire.setDateNaissance("31/02/2011");

        assertThatThrownBy(() -> service.ajouterEleve(formulaire))
                .isInstanceOf(RegleMetierException.class)
                .hasMessageContaining("jj/mm/aaaa")
                .extracting(exception -> ((RegleMetierException) exception).getChamp())
                .isEqualTo("dateNaissance");
    }

    @Test
    void refuse_un_code_massar_deja_utilise_par_un_autre_eleve() {
        when(eleveRepository.findByCodeMassarIgnoreCase("R132056718")).thenReturn(Optional.of(eleveExistant));
        EleveFormulaireDto formulaire = formulaireValide();
        formulaire.setCodeMassar("r132056718");

        assertThatThrownBy(() -> service.ajouterEleve(formulaire))
                .isInstanceOf(RegleMetierException.class)
                .hasMessageContaining("déjà utilisé")
                .extracting(exception -> ((RegleMetierException) exception).getChamp())
                .isEqualTo("codeMassar");
    }

    @Test
    void refuse_un_email_parent_deja_utilise_par_un_compte_d_un_autre_role() {
        when(utilisateurRepository.findByEmailIgnoreCase("parent.test@example.ma"))
                .thenReturn(Optional.of(utilisateur(20L, Role.ENSEIGNANT)));

        assertThatThrownBy(() -> service.ajouterEleve(formulaireValide()))
                .isInstanceOf(RegleMetierException.class)
                .hasMessageContaining("autre rôle")
                .extracting(exception -> ((RegleMetierException) exception).getChamp())
                .isEqualTo("parentEmail");
    }

    @Test
    void refuse_une_classe_qui_n_appartient_pas_a_l_annee_active() {
        AnneeScolaire autreAnnee = annee(2L);
        autreAnnee.setLibelle("2025-2026");
        when(classeRepository.findById(15L)).thenReturn(Optional.of(classe(15L, "3AC-2", "3AC", autreAnnee)));

        assertThatThrownBy(() -> service.ajouterEleve(formulaireValide()))
                .isInstanceOf(RegleMetierException.class)
                .hasMessageContaining("année scolaire active")
                .extracting(exception -> ((RegleMetierException) exception).getChamp())
                .isEqualTo("classeId");
    }

    @Test
    void refuse_un_niveau_qui_ne_correspond_pas_a_la_classe() {
        EleveFormulaireDto formulaire = formulaireValide();
        formulaire.setNiveau("1AC");

        assertThatThrownBy(() -> service.ajouterEleve(formulaire))
                .isInstanceOf(RegleMetierException.class)
                .hasMessageContaining("niveau choisi")
                .extracting(exception -> ((RegleMetierException) exception).getChamp())
                .isEqualTo("classeId");
    }

    @Test
    void refuse_un_sexe_invalide() {
        EleveFormulaireDto formulaire = formulaireValide();
        formulaire.setSexe("AUTRE");

        assertThatThrownBy(() -> service.ajouterEleve(formulaire))
                .isInstanceOf(RegleMetierException.class)
                .hasMessageContaining("sexe")
                .extracting(exception -> ((RegleMetierException) exception).getChamp())
                .isEqualTo("sexe");
    }

    @Test
    void refuse_une_classe_absente() {
        EleveFormulaireDto formulaire = formulaireValide();
        formulaire.setClasseId(null);

        assertThatThrownBy(() -> service.ajouterEleve(formulaire))
                .isInstanceOf(RegleMetierException.class)
                .hasMessageContaining("obligatoire")
                .extracting(exception -> ((RegleMetierException) exception).getChamp())
                .isEqualTo("classeId");
    }

    @Test
    void modification_refuse_le_changement_de_classe_si_l_eleve_a_deja_des_notes() {
        Classe ancienneClasse = classe(7L, "2AC-1", "2AC", annee);
        Inscription inscriptionExistante = inscription(50L, eleveExistant, ancienneClasse, annee,
                StatutInscription.VALIDEE);
        when(eleveRepository.findById(1L)).thenReturn(Optional.of(eleveExistant));
        when(inscriptionRepository.findByEleveIdAndAnneeScolaireId(1L, 1L))
                .thenReturn(Optional.of(inscriptionExistante));
        when(eleveRepository.findByCodeMassarIgnoreCase("R132056718")).thenReturn(Optional.of(eleveExistant));
        when(noteRepository.existsByInscriptionId(50L)).thenReturn(true);
        EleveFormulaireDto formulaire = formulaireValide();
        formulaire.setNom("Benali");
        formulaire.setPrenom("Lina");
        formulaire.setDateNaissance("12/05/2011");
        formulaire.setCodeMassar("R132056718");
        formulaire.setSexe("FEMININ");
        formulaire.setNiveau("3AC");
        formulaire.setClasseId(15L);

        assertThatThrownBy(() -> service.modifierEleve(1L, formulaire))
                .isInstanceOf(RegleMetierException.class)
                .hasMessageContaining("possède déjà des notes")
                .extracting(exception -> ((RegleMetierException) exception).getChamp())
                .isEqualTo("classeId");
        verify(eleveRepository, never()).save(any());
        verify(inscriptionRepository, never()).save(any());
    }

    @Test
    void nom_parent_existant_est_retourne_pour_un_email_connu() {
        when(parentRepository.findByEmailIgnoreCase("parent.existant@example.ma"))
                .thenReturn(Optional.of(parentExistant));

        assertThat(service.nomParentExistant("  parent.existant@example.ma  "))
                .contains("Khalid Benali");
        assertThat(service.nomParentExistant("   ")).isEmpty();
    }
}
