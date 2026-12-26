# Application de Gestion Scolaire — Lycée Ibn Khaldoun, Rabat

## Étape 0 — Analyse des maquettes et plan validé

Les 10 maquettes de `maquettes/` ont été analysées. Le dossier ne contenait aucun code
avant l'initialisation du projet.

### Décisions validées

- Statut `TRANSFERE` ajouté à l'enum des inscriptions, sans choix dans les formulaires.
- L'écran 04 crée l'élève, le parent et une inscription `EN_ATTENTE` pour l'année active
  et la classe choisie.
- L'écran 05 passe l'inscription existante de l'élève à `VALIDEE` avec la classe
  sélectionnée. S'il n'existe pas d'inscription pour l'année, il la crée `VALIDEE`.
  Une inscription déjà `VALIDEE` est refusée, ainsi qu'une réinscription d'un élève
  `TRANSFERE` sur la même année.
- **Saisie des notes (étape 8)** : vérifier côté serveur que l'inscription notée
  appartient bien à la classe de l'évaluation, en plus de l'appartenance de
  l'enseignant à la classe et à la matière.
- **Pages d'erreur (étape 13)** : pages propres 403, 404 et 500, sans détail
  technique.
- Un parent saisi avec un e-mail déjà utilisé par un autre parent est réutilisé
  (frères et sœurs). Si l'e-mail appartient à un autre rôle, une erreur est affichée.
- Les comptes de connexion des élèves et parents sans accès sont inactifs et peuvent
  avoir un e-mail et un mot de passe `NULL`.
- Adam Benali est en `1AC-1` et affiché `1AC-1 · Collège` sur le tableau de bord parent.
- « Évaluations à saisir » compte toutes les évaluations incomplètes (3 pour Karim,
  TC-3 comprise).
- Les alertes du tableau de bord administrateur sont calculées depuis la base et les
  données de démo produisent les 3 alertes de la maquette.
- Les branches sont fusionnées dans `main` avec `--no-ff`.
- JDK 21 installé à côté des autres JDK ; Docker Desktop démarré pour MySQL 8.

### Incohérences des maquettes corrigées

1. Moyenne de Lina : `14,31` (443,5 / 31), jamais `14,50`.
2. Codes Massar : la maquette 03 fait foi.
3. Écran 07 : Karim enseigne les Mathématiques ; la liste 3AC-2 ne contient que des
   élèves de 3AC-2.
4. Le coefficient 2 de l'écran 07 est celui de l'évaluation, pas celui de la matière.
5. Adam Benali est en 1AC (pas de 6AEP).
6. Dates affichées en jj/mm/aaaa ou « 14 déc. 2026 » ; notes avec virgule.

### Plan des étapes

| Étape | Branche | Contenu |
|---|---|---|
| 0 | `main` | Analyse des maquettes et plan |
| 1 | `feature/initialisation` | Maven, Java 21, MySQL 8 Docker, configuration, `.env`, README |
| 2 | `feature/gabarit-connexion` | Gabarit Thymeleaf commun et écran 01 statique |
| 3 | `feature/authentification` | Comptes, rôles, BCrypt, CSRF, redirection par rôle |
| 4 | `feature/donnees-demo` | Schéma Flyway complet, entités, repositories, démo reproductible |
| 5 | `feature/liste-eleves` | Liste, recherche, filtres, pagination 10, export CSV |
| 6 | `feature/ajout-eleve` | Ajout et modification d'un élève avec parent (écran 04) |
| 7 | `feature/inscriptions` | Inscriptions et règles d'unicité (écran 05) |
| 8 | `feature/saisie-notes` | Saisie des notes, compteur et moyenne provisoire (écran 07) |
| 9 | `feature/bulletins` | Calculs, bulletin 10, impression et PDF |
| 10 | `feature/dashboard-admin` | Tableau de bord administrateur (écran 02) |
| 11 | `feature/dashboard-enseignant` | Tableau de bord enseignant (écran 06) |
| 12 | `feature/dashboards-eleve-parent` | Tableaux de bord élève et parent (écrans 08 et 09) |
| 13 | `feature/securite-documentation` | Revue de sécurité, pages 403/404/500, docs, GitHub Actions |

### Étape 13 — Finalisation (terminée)

- **Revue de sécurité** : autorisation par URL et par donnée, CSRF, cookies de
  session, en-têtes HTTP, secrets dans Git et dans l'historique, pages d'erreur.
- **Problèmes corrigés** (commits `fix:` séparés) :
  1. cookie de session sans attribut `SameSite` → `HttpOnly`, `SameSite=Lax`,
     `Secure` activable par `SESSION_COOKIE_SECURE=true`, timeout 30 min ;
  2. en-têtes HTTP incomplets → ajout de `Content-Security-Policy`,
     `Referrer-Policy: no-referrer` et `Permissions-Policy` en complément de
     `X-Frame-Options: DENY`, `X-Content-Type-Options: nosniff` et
     `Cache-Control: no-store` ;
  3. pages d'erreur par défaut exposant un JSON technique (`timestamp`,
     `status`, `path`) → contrôleur `ErreurController` et vues propres
     `error/403`, `error/404`, `error/500` sans détail technique.
- **Secrets** : `.env` ignoré et absent de tous les commits ; aucun secret ni
  clé privée trouvé dans les objets Git (historique de toutes les branches
  vérifié).
- **Documentation** : README (installation depuis zéro), `CONTRIBUTING.md`,
  `docs/architecture.md`, `docs/routes.md`, `docs/database.md`,
  `docs/rapport-tests.md` et ce plan.
- **Intégration continue** : workflow `.github/workflows/ci.yml` (JDK 21,
  `mvn -B verify`). Il n'a pas encore été exécuté sur GitHub tant qu'aucun push
  n'a été effectué.
- **Vérification** : `mvn clean verify` et installation depuis un clone neuf
  dans un dossier temporaire avec une base MySQL séparée, sans toucher à la
  base de démonstration.

### Architecture et règles

- `com.gestionscolaire` : `config`, `controller`, `service`, `repository`, `entity`,
  `dto`, `mapper`, `exception`.
- `controller → service → repository` ; les contrôleurs ne manipulent que des DTO.
- MapStruct, Bean Validation, gestion d'erreurs via `@ResponseStatus` et
  `ErreurController`, logs SLF4J.
- Spring Boot `4.2.1`, Java 21, Maven, Thymeleaf, Spring Security, JPA,
  Flyway, MySQL 8, openhtmltopdf.
- Sécurité : BCrypt, CSRF, autorisation par URL et par donnée avec
  `@PreAuthorize` et contrôles de services, cookie de session `HttpOnly` +
  `SameSite=Lax` (+ `Secure` en production), en-têtes CSP/Referrer/Permissions,
  pages d'erreur 403/404/500 sans détail technique.
- Aucun secret versionné : `.env` ignoré, `.env.example` versionné ; historique
  Git vérifié sans secret.
- Tests automatisés : JUnit Jupiter 6.1.3, Mockito, MockMvc, Testcontainers
  MySQL 8.4, JaCoCo ; `mvn clean verify` et workflow GitHub Actions `mvn -B
  verify` (non exécuté tant qu'aucun push n'est fait).
