package com.gestionscolaire.service;

import com.gestionscolaire.dto.EleveListeDto;
import com.gestionscolaire.entity.StatutInscription;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class CsvElevesServiceTest {

    private final CsvElevesService service = new CsvElevesService();

    private EleveListeDto eleve(String nom, String prenom, String codeMassar, String classe,
                                String parent, StatutInscription statut) {
        EleveListeDto dto = new EleveListeDto();
        dto.setId(1L);
        dto.setNom(nom);
        dto.setPrenom(prenom);
        dto.setCodeMassar(codeMassar);
        dto.setClasse(classe);
        dto.setParentNomComplet(parent);
        dto.setStatut(statut);
        return dto;
    }

    @Test
    void genere_un_csv_utf8_avec_bom_entete_et_lignes() {
        byte[] resultat = service.generer(List.of(
                eleve("Benali", "Lina", "R132056718", "3AC-2", "Khalid Benali", StatutInscription.VALIDEE)));

        String csv = new String(resultat, StandardCharsets.UTF_8);
        assertThat(csv).startsWith("\uFEFFNom;Prénom;Code Massar;Classe;Parent / tuteur;Statut\r\n");
        assertThat(csv).contains("Benali;Lina;R132056718;3AC-2;Khalid Benali;Inscrit\r\n");
    }

    @Test
    void echappe_les_separateurs_guillemets_et_retours_ligne() {
        byte[] resultat = service.generer(List.of(
                eleve("A;B", "Dr \"X\"", "R000000001", "3AC\n2", "Parent\tTest", StatutInscription.EN_ATTENTE)));

        String csv = new String(resultat, StandardCharsets.UTF_8);
        assertThat(csv).contains("\"A;B\";\"Dr \"\"X\"\"\";R000000001;\"3AC\n2\";\"Parent\tTest\";En attente\r\n");
    }

    @Test
    void neutralise_les_formules_en_debut_de_cellule() {
        byte[] resultat = service.generer(List.of(
                eleve("=CMD()", "+1", "-2", "@SUM", "\t=1+1", StatutInscription.INCOMPLET)));

        String csv = new String(resultat, StandardCharsets.UTF_8);
        assertThat(csv).contains("'=CMD();'+1;'-2;'@SUM;\"'\t=1+1\";Dossier incomplet\r\n");
    }

    @Test
    void genere_un_entete_seul_pour_une_liste_vide() {
        String csv = new String(service.generer(List.of()), StandardCharsets.UTF_8);

        assertThat(csv).isEqualTo("\uFEFFNom;Prénom;Code Massar;Classe;Parent / tuteur;Statut\r\n");
    }
}
