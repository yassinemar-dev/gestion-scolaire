package com.gestionscolaire.service;

import com.gestionscolaire.dto.BulletinDto;
import com.gestionscolaire.dto.DerniereNoteDto;
import com.gestionscolaire.dto.EnfantDashboardDto;
import com.gestionscolaire.dto.SelectionBulletinDto;
import com.gestionscolaire.dto.TableauBordParentDto;
import com.gestionscolaire.entity.AnneeScolaire;
import com.gestionscolaire.entity.Role;
import com.gestionscolaire.entity.StatutInscription;
import com.gestionscolaire.exception.AccesRefuseException;
import com.gestionscolaire.repository.AbsenceRepository;
import com.gestionscolaire.repository.AnneeScolaireRepository;
import com.gestionscolaire.repository.NoteRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Calcule le tableau de bord du parent connecté à partir des bulletins de
 * ses seuls enfants. La moyenne et le rang proviennent de BulletinService.
 */
@Service
@Transactional(readOnly = true)
public class DashboardParentService {

    private static final int LIMITE_DERNIERES_NOTES = 3;
    private static final String[] COULEURS_ENFANTS = {"vert", "sarcelle", "bleu", "violet", "orange"};

    private final AnneeScolaireRepository anneeScolaireRepository;
    private final BulletinService bulletinService;
    private final AbsenceRepository absenceRepository;
    private final NoteRepository noteRepository;
    private final int semestre;

    public DashboardParentService(AnneeScolaireRepository anneeScolaireRepository,
                                  BulletinService bulletinService,
                                  AbsenceRepository absenceRepository,
                                  NoteRepository noteRepository,
                                  @Value("${app.demo.semestre:1}") int semestre) {
        this.anneeScolaireRepository = anneeScolaireRepository;
        this.bulletinService = bulletinService;
        this.absenceRepository = absenceRepository;
        this.noteRepository = noteRepository;
        this.semestre = semestre;
    }

    public TableauBordParentDto charger(ComptePrincipal compte) {
        if (compte == null || compte.getRole() != Role.PARENT) {
            throw new AccesRefuseException("Accès refusé.");
        }
        AnneeScolaire annee = anneeScolaireRepository.findByActiveTrue()
                .orElseThrow(() -> new IllegalStateException("Aucune année scolaire active"));
        String sousTitre = "Suivi de vos enfants · Semestre " + semestre;

        List<SelectionBulletinDto> enfants = new ArrayList<>(bulletinService.enfantsDuParent(compte));
        enfants.sort(Comparator.comparing(SelectionBulletinDto::getEleveId));
        if (enfants.isEmpty()) {
            return new TableauBordParentDto(sousTitre, List.of(), null, null, List.of());
        }

        List<Long> eleveIds = enfants.stream().map(SelectionBulletinDto::getEleveId).toList();
        Map<Long, long[]> absences = DashboardAbsences.charger(
                absenceRepository, eleveIds, annee.getDateDebut(), annee.getDateFin());

        List<EnfantDashboardDto> cartes = new ArrayList<>();
        for (int index = 0; index < enfants.size(); index++) {
            SelectionBulletinDto selection = enfants.get(index);
            BulletinDto bulletin = bulletinService.bulletinPour(selection.getEleveId(), compte);
            long[] compteurs = absences.getOrDefault(selection.getEleveId(), new long[]{0L, 0L});
            long total = compteurs[0];
            long justifiees = compteurs[1];
            cartes.add(new EnfantDashboardDto(
                    selection.getEleveId(),
                    bulletin.getNom(),
                    bulletin.getPrenom(),
                    selection.getInitiales(),
                    COULEURS_ENFANTS[index % COULEURS_ENFANTS.length],
                    bulletin.getClasseNom(),
                    niveauLibelle(bulletin.getClasseNom()),
                    bulletin.getMoyenneGenerale(),
                    bulletin.getRang(),
                    total,
                    justifiees,
                    total - justifiees
            ));
        }

        SelectionBulletinDto premier = enfants.get(0);
        List<DerniereNoteDto> dernieresNotes = DashboardNotes.convertir(
                noteRepository.trouverDernieresNotesEleve(
                        premier.getEleveId(), annee.getId(), semestre, StatutInscription.TRANSFERE,
                        PageRequest.of(0, LIMITE_DERNIERES_NOTES)));

        return new TableauBordParentDto(
                sousTitre,
                List.copyOf(cartes),
                premier.getPrenom(),
                "/parent/bulletins/" + premier.getEleveId(),
                dernieresNotes
        );
    }

    private String niveauLibelle(String classeNom) {
        if (classeNom == null) {
            return "";
        }
        String nom = classeNom.trim().toUpperCase(Locale.ROOT);
        if (nom.startsWith("1AC") || nom.startsWith("2AC") || nom.startsWith("3AC")) {
            return "Collège";
        }
        if (nom.startsWith("TC") || nom.startsWith("1BAC") || nom.startsWith("2BAC")) {
            return "Lycée";
        }
        if (nom.startsWith("1AEP") || nom.startsWith("2AEP") || nom.startsWith("3AEP")
                || nom.startsWith("4AEP") || nom.startsWith("5AEP") || nom.startsWith("6AEP")) {
            return "Primaire";
        }
        return "";
    }
}
