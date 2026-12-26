-- =====================================================================
-- V3 : compléments du MLD (colonnes facultatives, sans affichage écran)
-- =====================================================================

ALTER TABLE eleve
    ADD COLUMN adresse VARCHAR(255) NULL AFTER sexe;

ALTER TABLE parent
    ADD COLUMN telephone VARCHAR(20) NULL AFTER email;

ALTER TABLE enseignant
    ADD COLUMN specialite VARCHAR(100) NULL AFTER prenom;
