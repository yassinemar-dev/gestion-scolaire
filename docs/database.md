# Base de données

## Vue d'ensemble

- SGBD : **MySQL 8.4** (`mysql:8.4`), service `db` de `compose.yaml`.
- Base par défaut : `gestion_scolaire`, utilisateur applicatif `gs_user`.
- Accès : JDBC MySQL, pool HikariCP de Spring Boot, JPA/Hibernate en
  `ddl-auto: validate` (le schéma est créé exclusivement par Flyway).
- Migrations versionnées dans `src/main/resources/db/migration` :
  - `V1__creation_utilisateur.sql` : table `utilisateur` (email/mot de passe
    nullable pour les comptes inactifs, e-mail unique, rôle, `actif`) ;
  - `V2__schema_complet.sql` : les 16 autres tables métier, clés étrangères et
    contraintes ;
  - `V3__complements_mld.sql` : `eleve.adresse`, `parent.telephone`,
    `enseignant.specialite` (colonnes facultatives non affichées).

Le diagramme entité-association complet et l'historique des écarts par rapport
au MLD initial sont dans [`schema.md`](schema.md).

## Tables principales

| Domaine | Tables |
|---|---|
| Comptes et acteurs | `utilisateur`, `eleve`, `parent`, `enseignant`, `parent_eleve` |
| Scolarité | `annee_scolaire`, `classe`, `inscription`, `matiere`, `enseignement` |
| Évaluations | `evaluation`, `note` |
| Vie scolaire | `absence`, `seance`, `appreciation`, `decision_conseil` |
| Messagerie (schéma seul) | `message` |

## Contraintes importantes

- `utilisateur.email` et `parent.email` uniques ; `eleve.code_massar` unique
  au format `^[A-Z][0-9]{9}$`.
- Un compte actif exige un e-mail et un mot de passe non nuls.
- Une inscription unique par élève et par année
  (`UNIQUE (eleve_id, annee_scolaire_id)`), statut parmi `VALIDEE`,
  `EN_ATTENTE`, `INCOMPLET`, `TRANSFERE`.
- Un enseignement unique par classe et matière ; le coefficient de la matière
  appartient à l'enseignement (`enseignement.coefficient`).
- Une évaluation unique par enseignement, libellé et semestre ; coefficient
  propre à l'évaluation.
- Une note unique par évaluation et inscription, `0 <= valeur <= 20` ; une note
  absente est simplement une ligne absente (jamais 0).
- Une absence unique par élève, date et demi-journée ; `motif` nullable.
- Une séance unique par enseignement, jour et heure de début ; `heure_fin >
  heure_debut`.
- Appréciation unique par élève/matière/année/semestre ; décision du conseil
  unique par élève/année/semestre.
- Toutes les relations sont protégées par des clés étrangères ; `parent_eleve`
  est supprimée en cascade avec le parent ou l'élève.

## Requêtes et performances

- Les repositories utilisent Spring Data JPA et des requêtes JPQL avec
  `join fetch` pour éviter les N+1.
- `DashboardAdminService` : 7 requêtes SQL constantes pour `GET /admin`.
- `DashboardEnseignantService` : 7 requêtes pour le tableau de bord (9 au total
  avec le profil de la topbar), notes détaillées par évaluation/inscription pour
  apparier les mêmes élèves dans la tendance.
- `BulletinService` : chargement groupé par classe (9 requêtes pour l'admin,
  10 pour un élève/parent avec le contrôle d'appartenance).
- Les tableaux de bord élève et parent réutilisent `BulletinService` pour les
  moyennes et rangs et chargent absences, prochain devoir, dernières notes et
  séances par des requêtes filtrées par élève.

## Profils et bases séparées

- Profil `dev` : base `gestion_scolaire` ; les initialiseurs créent les comptes
  et les données de démonstration (1 248 élèves, 22 395 notes, etc.) au premier
  démarrage uniquement.
- Profil `test` : **Testcontainers** démarre une base MySQL 8.4 jetable
  (`gestion_scolaire_test`) ; aucune connexion à la base de démonstration.
- Pour une installation de vérification dans un clone neuf, utiliser un
  `DB_NAME` distinct (par exemple `gestion_scolaire_clone`) et un port HTTP
  distinct (`SERVER_PORT=8082`) : le conteneur/connexion reste isolé de la base
  de démonstration.

## Commandes utiles

```bash
# Démarrer MySQL
docker compose up -d
docker compose ps

# Accéder au client MySQL du conteneur
docker compose exec db sh -c 'mysql -u"$MYSQL_USER" -p"$MYSQL_PASSWORD" "$MYSQL_DATABASE"'

# Voir les migrations appliquées (table flyway_schema_history)
docker compose exec db sh -c 'mysql -u"$MYSQL_USER" -p"$MYSQL_PASSWORD" "$MYSQL_DATABASE" -e "SELECT version, description, success FROM flyway_schema_history;"'

# Tout réinitialiser (supprime le volume et les données locales)
docker compose down -v
```

## Sécurité des accès à la base

- Les identifiants viennent de `.env` (non versionné) ou de variables
  d'environnement ; `.env.example` ne contient que des exemples.
- L'URL JDBC par défaut vise le MySQL local Docker sans TLS
  (`useSSL=false&allowPublicKeyRetrieval=true`), ce qui convient au
  développement local ; en production, utiliser un compte dédié à privilèges
  restreints, un réseau privé et TLS (`useSSL=true`).
- Le profil `dev` et les comptes de démonstration ne doivent pas être utilisés
  tels quels en production : définir un profil et des mots de passe forts.
