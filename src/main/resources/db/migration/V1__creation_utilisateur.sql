CREATE TABLE utilisateur (
    id BIGINT NOT NULL AUTO_INCREMENT,
    email VARCHAR(255) NULL,
    mot_de_passe VARCHAR(100) NULL,
    nom VARCHAR(100) NOT NULL,
    prenom VARCHAR(100) NOT NULL,
    role VARCHAR(20) NOT NULL,
    actif BOOLEAN NOT NULL DEFAULT TRUE,
    PRIMARY KEY (id),
    CONSTRAINT uk_utilisateur_email UNIQUE (email),
    CONSTRAINT chk_utilisateur_role CHECK (role IN ('ADMIN', 'ENSEIGNANT', 'ELEVE', 'PARENT')),
    CONSTRAINT chk_utilisateur_compte_actif CHECK (actif = FALSE OR (email IS NOT NULL AND mot_de_passe IS NOT NULL))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;
