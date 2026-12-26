-- =====================================================================
-- V2 : schéma complet de l'application de gestion scolaire
-- La table utilisateur est créée par V1 (nom et prenom déjà présents).
-- =====================================================================

CREATE TABLE annee_scolaire (
    id BIGINT NOT NULL AUTO_INCREMENT,
    libelle VARCHAR(20) NOT NULL,
    date_debut DATE NOT NULL,
    date_fin DATE NOT NULL,
    active BOOLEAN NOT NULL DEFAULT FALSE,
    PRIMARY KEY (id),
    CONSTRAINT uk_annee_scolaire_libelle UNIQUE (libelle),
    CONSTRAINT ck_annee_scolaire_dates CHECK (date_fin > date_debut)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE classe (
    id BIGINT NOT NULL AUTO_INCREMENT,
    nom VARCHAR(20) NOT NULL,
    niveau VARCHAR(10) NOT NULL,
    annee_scolaire_id BIGINT NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_classe_nom_annee UNIQUE (nom, annee_scolaire_id),
    CONSTRAINT ck_classe_niveau CHECK (niveau IN ('1AC', '2AC', '3AC', 'TC', '1BAC', '2BAC')),
    CONSTRAINT fk_classe_annee_scolaire FOREIGN KEY (annee_scolaire_id) REFERENCES annee_scolaire (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE matiere (
    id BIGINT NOT NULL AUTO_INCREMENT,
    nom VARCHAR(100) NOT NULL,
    ordre INT NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_matiere_nom UNIQUE (nom),
    CONSTRAINT uk_matiere_ordre UNIQUE (ordre),
    CONSTRAINT ck_matiere_ordre CHECK (ordre > 0)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE enseignant (
    id BIGINT NOT NULL AUTO_INCREMENT,
    nom VARCHAR(100) NOT NULL,
    prenom VARCHAR(100) NOT NULL,
    utilisateur_id BIGINT NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_enseignant_utilisateur UNIQUE (utilisateur_id),
    CONSTRAINT fk_enseignant_utilisateur FOREIGN KEY (utilisateur_id) REFERENCES utilisateur (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE eleve (
    id BIGINT NOT NULL AUTO_INCREMENT,
    nom VARCHAR(100) NOT NULL,
    prenom VARCHAR(100) NOT NULL,
    date_naissance DATE NOT NULL,
    code_massar CHAR(10) NOT NULL,
    sexe VARCHAR(10) NOT NULL,
    utilisateur_id BIGINT NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_eleve_code_massar UNIQUE (code_massar),
    CONSTRAINT uk_eleve_utilisateur UNIQUE (utilisateur_id),
    CONSTRAINT ck_eleve_sexe CHECK (sexe IN ('MASCULIN', 'FEMININ')),
    CONSTRAINT ck_eleve_code_massar CHECK (code_massar REGEXP '^[A-Z][0-9]{9}$'),
    CONSTRAINT fk_eleve_utilisateur FOREIGN KEY (utilisateur_id) REFERENCES utilisateur (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE parent (
    id BIGINT NOT NULL AUTO_INCREMENT,
    nom_complet VARCHAR(150) NOT NULL,
    email VARCHAR(255) NOT NULL,
    utilisateur_id BIGINT NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_parent_email UNIQUE (email),
    CONSTRAINT uk_parent_utilisateur UNIQUE (utilisateur_id),
    CONSTRAINT fk_parent_utilisateur FOREIGN KEY (utilisateur_id) REFERENCES utilisateur (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE parent_eleve (
    parent_id BIGINT NOT NULL,
    eleve_id BIGINT NOT NULL,
    PRIMARY KEY (parent_id, eleve_id),
    CONSTRAINT fk_parent_eleve_parent FOREIGN KEY (parent_id) REFERENCES parent (id) ON DELETE CASCADE,
    CONSTRAINT fk_parent_eleve_eleve FOREIGN KEY (eleve_id) REFERENCES eleve (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE inscription (
    id BIGINT NOT NULL AUTO_INCREMENT,
    eleve_id BIGINT NOT NULL,
    classe_id BIGINT NOT NULL,
    annee_scolaire_id BIGINT NOT NULL,
    date_inscription DATE NOT NULL,
    statut VARCHAR(20) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_inscription_eleve_annee UNIQUE (eleve_id, annee_scolaire_id),
    CONSTRAINT ck_inscription_statut CHECK (statut IN ('VALIDEE', 'EN_ATTENTE', 'INCOMPLET', 'TRANSFERE')),
    CONSTRAINT fk_inscription_eleve FOREIGN KEY (eleve_id) REFERENCES eleve (id),
    CONSTRAINT fk_inscription_classe FOREIGN KEY (classe_id) REFERENCES classe (id),
    CONSTRAINT fk_inscription_annee FOREIGN KEY (annee_scolaire_id) REFERENCES annee_scolaire (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE enseignement (
    id BIGINT NOT NULL AUTO_INCREMENT,
    enseignant_id BIGINT NOT NULL,
    classe_id BIGINT NOT NULL,
    matiere_id BIGINT NOT NULL,
    coefficient DECIMAL(4, 2) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_enseignement_classe_matiere UNIQUE (classe_id, matiere_id),
    CONSTRAINT ck_enseignement_coefficient CHECK (coefficient > 0),
    CONSTRAINT fk_enseignement_enseignant FOREIGN KEY (enseignant_id) REFERENCES enseignant (id),
    CONSTRAINT fk_enseignement_classe FOREIGN KEY (classe_id) REFERENCES classe (id),
    CONSTRAINT fk_enseignement_matiere FOREIGN KEY (matiere_id) REFERENCES matiere (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE evaluation (
    id BIGINT NOT NULL AUTO_INCREMENT,
    enseignement_id BIGINT NOT NULL,
    libelle VARCHAR(100) NOT NULL,
    semestre INT NOT NULL,
    date_evaluation DATE NOT NULL,
    coefficient DECIMAL(4, 2) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_evaluation_enseignement_libelle_semestre UNIQUE (enseignement_id, libelle, semestre),
    CONSTRAINT ck_evaluation_semestre CHECK (semestre IN (1, 2)),
    CONSTRAINT ck_evaluation_coefficient CHECK (coefficient > 0),
    CONSTRAINT fk_evaluation_enseignement FOREIGN KEY (enseignement_id) REFERENCES enseignement (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE note (
    id BIGINT NOT NULL AUTO_INCREMENT,
    evaluation_id BIGINT NOT NULL,
    inscription_id BIGINT NOT NULL,
    valeur DECIMAL(4, 2) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_note_evaluation_inscription UNIQUE (evaluation_id, inscription_id),
    CONSTRAINT ck_note_valeur CHECK (valeur >= 0 AND valeur <= 20),
    CONSTRAINT fk_note_evaluation FOREIGN KEY (evaluation_id) REFERENCES evaluation (id),
    CONSTRAINT fk_note_inscription FOREIGN KEY (inscription_id) REFERENCES inscription (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE absence (
    id BIGINT NOT NULL AUTO_INCREMENT,
    eleve_id BIGINT NOT NULL,
    date_absence DATE NOT NULL,
    demi_journee VARCHAR(12) NOT NULL,
    justifiee BOOLEAN NOT NULL DEFAULT FALSE,
    motif VARCHAR(255) NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_absence_eleve_date_demi_journee UNIQUE (eleve_id, date_absence, demi_journee),
    CONSTRAINT ck_absence_demi_journee CHECK (demi_journee IN ('MATIN', 'APRES_MIDI')),
    CONSTRAINT fk_absence_eleve FOREIGN KEY (eleve_id) REFERENCES eleve (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE message (
    id BIGINT NOT NULL AUTO_INCREMENT,
    expediteur_id BIGINT NOT NULL,
    destinataire_id BIGINT NOT NULL,
    objet VARCHAR(200) NOT NULL,
    contenu TEXT NOT NULL,
    date_envoi DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    lu BOOLEAN NOT NULL DEFAULT FALSE,
    PRIMARY KEY (id),
    CONSTRAINT ck_message_destinataires CHECK (expediteur_id <> destinataire_id),
    CONSTRAINT fk_message_expediteur FOREIGN KEY (expediteur_id) REFERENCES utilisateur (id),
    CONSTRAINT fk_message_destinataire FOREIGN KEY (destinataire_id) REFERENCES utilisateur (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE seance (
    id BIGINT NOT NULL AUTO_INCREMENT,
    enseignement_id BIGINT NOT NULL,
    jour VARCHAR(10) NOT NULL,
    heure_debut TIME NOT NULL,
    heure_fin TIME NOT NULL,
    salle VARCHAR(50) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_seance_enseignement_jour_heure UNIQUE (enseignement_id, jour, heure_debut),
    CONSTRAINT ck_seance_jour CHECK (jour IN ('LUNDI', 'MARDI', 'MERCREDI', 'JEUDI', 'VENDREDI', 'SAMEDI')),
    CONSTRAINT ck_seance_heures CHECK (heure_fin > heure_debut),
    CONSTRAINT fk_seance_enseignement FOREIGN KEY (enseignement_id) REFERENCES enseignement (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE appreciation (
    id BIGINT NOT NULL AUTO_INCREMENT,
    eleve_id BIGINT NOT NULL,
    matiere_id BIGINT NOT NULL,
    annee_scolaire_id BIGINT NOT NULL,
    semestre INT NOT NULL,
    texte VARCHAR(255) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_appreciation_eleve_matiere_annee_semestre UNIQUE (eleve_id, matiere_id, annee_scolaire_id, semestre),
    CONSTRAINT ck_appreciation_semestre CHECK (semestre IN (1, 2)),
    CONSTRAINT fk_appreciation_eleve FOREIGN KEY (eleve_id) REFERENCES eleve (id),
    CONSTRAINT fk_appreciation_matiere FOREIGN KEY (matiere_id) REFERENCES matiere (id),
    CONSTRAINT fk_appreciation_annee FOREIGN KEY (annee_scolaire_id) REFERENCES annee_scolaire (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE decision_conseil (
    id BIGINT NOT NULL AUTO_INCREMENT,
    eleve_id BIGINT NOT NULL,
    annee_scolaire_id BIGINT NOT NULL,
    semestre INT NOT NULL,
    decision VARCHAR(100) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_decision_eleve_annee_semestre UNIQUE (eleve_id, annee_scolaire_id, semestre),
    CONSTRAINT ck_decision_semestre CHECK (semestre IN (1, 2)),
    CONSTRAINT fk_decision_eleve FOREIGN KEY (eleve_id) REFERENCES eleve (id),
    CONSTRAINT fk_decision_annee FOREIGN KEY (annee_scolaire_id) REFERENCES annee_scolaire (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;
