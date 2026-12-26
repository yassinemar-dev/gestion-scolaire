package com.gestionscolaire.service;

import com.gestionscolaire.dto.EleveListeDto;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class CsvElevesService {

    private static final String BOM_UTF8 = "\uFEFF";
    private static final String SEPARATEUR = ";";
    private static final String FIN_LIGNE = "\r\n";

    public byte[] generer(List<EleveListeDto> eleves) {
        StringBuilder csv = new StringBuilder(BOM_UTF8);
        csv.append(String.join(SEPARATEUR, "Nom", "Prénom", "Code Massar", "Classe", "Parent / tuteur", "Statut"))
                .append(FIN_LIGNE);

        for (EleveListeDto eleve : eleves) {
            csv.append(ligne(
                    eleve.getNom(),
                    eleve.getPrenom(),
                    eleve.getCodeMassar(),
                    eleve.getClasse(),
                    eleve.getParentNomComplet(),
                    eleve.getLibelleStatut()
            )).append(FIN_LIGNE);
        }
        return csv.toString().getBytes(StandardCharsets.UTF_8);
    }

    private String ligne(String... cellules) {
        return Arrays.stream(cellules)
                .map(this::cellule)
                .collect(Collectors.joining(SEPARATEUR));
    }

    private String cellule(String valeur) {
        String texte = valeur == null ? "" : valeur;

        // Protection contre l'injection de formules dans Excel / LibreOffice.
        String sansEspaces = texte.stripLeading();
        if (!sansEspaces.isEmpty() && "=+-@\t\r".indexOf(sansEspaces.charAt(0)) >= 0) {
            texte = "'" + texte;
        }

        if (texte.contains(SEPARATEUR) || texte.contains("\"") || texte.contains("\n")
                || texte.contains("\r") || texte.contains("\t")) {
            return "\"" + texte.replace("\"", "\"\"") + "\"";
        }
        return texte;
    }
}
