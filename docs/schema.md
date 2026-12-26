# Schéma de la base de données

Migrations Flyway :

- `V1__creation_utilisateur.sql` : table `utilisateur` (nom et prénom déjà présents).
- `V2__schema_complet.sql` : les 16 autres tables métier, clés étrangères et contraintes.

## Diagramme entité-association (Mermaid)

```mermaid
erDiagram
    UTILISATEUR {
        bigint id PK
        varchar email UK "NULL si compte inactif"
        varchar mot_de_passe "BCrypt, NULL si compte inactif"
        varchar nom
        varchar prenom
        varchar role "ADMIN, ENSEIGNANT, ELEVE, PARENT"
        boolean actif
    }

    ANNEE_SCOLAIRE {
        bigint id PK
        varchar libelle UK
        date date_debut
        date date_fin
        boolean active
    }

    CLASSE {
        bigint id PK
        varchar nom "unique avec annee_scolaire_id"
        varchar niveau "1AC, 2AC, 3AC, TC, 1BAC, 2BAC"
        bigint annee_scolaire_id FK
    }

    MATIERE {
        bigint id PK
        varchar nom UK
        int ordre UK
    }

    ENSEIGNANT {
        bigint id PK
        varchar nom
        varchar prenom
        bigint utilisateur_id FK "unique"
    }

    ELEVE {
        bigint id PK
        varchar nom
        varchar prenom
        date date_naissance
        char code_massar UK "1 lettre + 9 chiffres"
        varchar sexe "MASCULIN, FEMININ"
        bigint utilisateur_id FK "unique"
    }

    PARENT {
        bigint id PK
        varchar nom_complet
        varchar email UK
        bigint utilisateur_id FK "unique"
    }

    PARENT_ELEVE {
        bigint parent_id PK, FK
        bigint eleve_id PK, FK
    }

    INSCRIPTION {
        bigint id PK
        bigint eleve_id FK "unique avec annee_scolaire_id"
        bigint classe_id FK
        bigint annee_scolaire_id FK
        date date_inscription
        varchar statut "VALIDEE, EN_ATTENTE, INCOMPLET, TRANSFERE"
    }

    ENSEIGNEMENT {
        bigint id PK
        bigint enseignant_id FK
        bigint classe_id FK "unique avec matiere_id"
        bigint matiere_id FK
        decimal coefficient "coefficient de la matiere dans la classe"
    }

    EVALUATION {
        bigint id PK
        bigint enseignement_id FK
        varchar libelle
        int semestre "1 ou 2"
        date date_evaluation
        decimal coefficient "coefficient de l'evaluation"
    }

    NOTE {
        bigint id PK
        bigint evaluation_id FK "unique avec inscription_id"
        bigint inscription_id FK
        decimal valeur "entre 0 et 20"
    }

    ABSENCE {
        bigint id PK
        bigint eleve_id FK
        date date_absence
        varchar demi_journee "MATIN, APRES_MIDI"
        boolean justifiee
        varchar motif "NULL si non justifiee"
    }

    MESSAGE {
        bigint id PK
        bigint expediteur_id FK
        bigint destinataire_id FK
        varchar objet
        text contenu
        datetime date_envoi
        boolean lu
    }

    SEANCE {
        bigint id PK
        bigint enseignement_id FK
        varchar jour "LUNDI a SAMEDI"
        time heure_debut
        time heure_fin
        varchar salle
    }

    APPRECIATION {
        bigint id PK
        bigint eleve_id FK
        bigint matiere_id FK
        bigint annee_scolaire_id FK
        int semestre
        varchar texte
    }

    DECISION_CONSEIL {
        bigint id PK
        bigint eleve_id FK
        bigint annee_scolaire_id FK
        int semestre
        varchar decision
    }

    UTILISATEUR ||--o| ELEVE : "compte de l'eleve"
    UTILISATEUR ||--o| PARENT : "compte du parent"
    UTILISATEUR ||--o| ENSEIGNANT : "compte de l'enseignant"
    UTILISATEUR ||--o{ MESSAGE : "expediteur"
    UTILISATEUR ||--o{ MESSAGE : "destinataire"
    ANNEE_SCOLAIRE ||--o{ CLASSE : "contient"
    ANNEE_SCOLAIRE ||--o{ INSCRIPTION : "concerne"
    ANNEE_SCOLAIRE ||--o{ APPRECIATION : "concerne"
    ANNEE_SCOLAIRE ||--o{ DECISION_CONSEIL : "concerne"
    CLASSE ||--o{ INSCRIPTION : "accueille"
    CLASSE ||--o{ ENSEIGNEMENT : "propose"
    ELEVE ||--o{ INSCRIPTION : "s'inscrit"
    ELEVE ||--o{ PARENT_ELEVE : "est rattache"
    PARENT ||--o{ PARENT_ELEVE : "est rattache"
    ELEVE ||--o{ ABSENCE : "cumule"
    ELEVE ||--o{ APPRECIATION : "recoit"
    ELEVE ||--o{ DECISION_CONSEIL : "recoit"
    MATIERE ||--o{ ENSEIGNEMENT : "est enseignee"
    MATIERE ||--o{ APPRECIATION : "concerne"
    ENSEIGNANT ||--o{ ENSEIGNEMENT : "assure"
    ENSEIGNEMENT ||--o{ EVALUATION : "est evalue"
    ENSEIGNEMENT ||--o{ SEANCE : "est planifie"
    EVALUATION ||--o{ NOTE : "produit"
    INSCRIPTION ||--o{ NOTE : "porte"
```

## Contraintes principales

- `utilisateur.email` unique ; `email` et `mot_de_passe` peuvent être `NULL` pour les
  comptes inactifs ; un compte actif doit avoir un e-mail et un mot de passe.
- `eleve.code_massar` unique, au format `^[A-Z][0-9]{9}$`.
- `parent.email` unique.
- Une seule inscription par élève et par année : `UNIQUE (eleve_id, annee_scolaire_id)`.
- `inscription.statut` limité à `VALIDEE`, `EN_ATTENTE`, `INCOMPLET`, `TRANSFERE`.
- Un seul enseignement par classe et matière : `UNIQUE (classe_id, matiere_id)`.
- Une évaluation est unique par enseignement, libellé et semestre.
- Une seule note par évaluation et par inscription, avec `0 <= valeur <= 20`.
- Une seule absence par élève, date et demi-journée.
- `seance.heure_fin > seance.heure_debut`, pas de doublon enseignement/jour/heure.
- Appréciation unique par élève, matière, année et semestre.
- Décision du conseil unique par élève, année et semestre.
- Toutes les relations sont protégées par des clés étrangères ; `parent_eleve` est
  supprimée en cascade avec le parent ou l'élève.
