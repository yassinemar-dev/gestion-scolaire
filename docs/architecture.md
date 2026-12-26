# Architecture de l'application

## Vue d'ensemble

L'application de gestion scolaire du Lycée Ibn Khaldoun est une application web
monolithique Spring Boot 4.2.1, Java 21, rendue côté serveur avec Thymeleaf et
persistée dans MySQL 8.4. Elle couvre quatre espaces :

| Espace | Rôle | Point d'entrée |
|---|---|---|
| Administration | `ADMIN` | `/admin` |
| Enseignant | `ENSEIGNANT` | `/enseignant` |
| Élève | `ELEVE` | `/eleve` |
| Parent | `PARENT` | `/parent` |

Le projet est découpé en couches strictes :

```text
Navigateur
   │ HTTP/HTML (Thymeleaf, CSS/JS locaux)
   ▼
Controller (@Controller, @PreAuthorize, DTO de vue)
   │
   ▼
Service (@Service, @Transactional, règles métier et contrôle d'appartenance)
   │
   ▼
Repository (Spring Data JPA, requêtes JPQL groupées)
   │
   ▼
MySQL 8.4 (migrations Flyway V1 à V3)
```

## Organisation des packages

- `com.gestionscolaire.config` : `SecurityConfig` (URL, rôles, login/logout,
  BCrypt, en-têtes HTTP), initialiseurs de démonstration `@Profile("dev")`.
- `com.gestionscolaire.controller` : contrôleurs MVC et gestion des pages
  d'erreur (`ErreurController`). Les URL sont listées dans `docs/routes.md`.
- `com.gestionscolaire.service` : règles métier, calculs de bulletins, de
  tableaux de bord et de PDF, contrôle des données accessibles.
- `com.gestionscolaire.repository` : interfaces Spring Data JPA. Les requêtes
  agrégées évitent les N+1 (7 requêtes pour le tableau de bord admin, 7 pour le
  tableau de bord enseignant, requêtes groupées pour le bulletin).
- `com.gestionscolaire.entity` : 16 entités JPA et enums (`Role`,
  `StatutInscription`, `JourSemaine`, `DemiJournee`, `Sexe`).
- `com.gestionscolaire.dto` : objets de transfert vers les vues ; aucun entity
  n'est exposé directement au template.
- `com.gestionscolaire.mapper` : `EleveMapper` MapStruct pour les lignes de la
  liste des élèves.
- `com.gestionscolaire.exception` : `RegleMetierException` (erreurs de
  formulaire) et `AccesRefuseException` (403 métier).

## Choix de conception

### Sécurité

- **URL** : `SecurityConfig` applique `hasRole(...)` sur `/admin/**`,
  `/enseignant/**`, `/eleve/**` et `/parent/**` ; les ressources statiques,
  `/login` et `/error` sont publics, toute autre URL exige une authentification.
- **Données** : les services vérifient l'appartenance (enseignant à ses classes
  et matières, élève à son bulletin, parent à ses enfants) et les
  identifiants d'inscription envoyés par les formulaires. Une erreur
  d'appartenance produit un 403.
- **CSRF** : activé par défaut sur les formulaires POST (connexion, inscription,
  saisie des notes, ajout/modification d'élève, déconnexion). Les formulaires
  Thymeleaf avec `th:action` incluent automatiquement le jeton.
- **Session** : cookie `JSESSIONID` avec `HttpOnly`, `SameSite=Lax`, durée de
  30 minutes ; `Secure` est activé par `SESSION_COOKIE_SECURE=true` derrière
  HTTPS. La session est invalidée à la déconnexion et le cookie supprimé.
- **En-têtes** : `Content-Security-Policy` restrictive (scripts locaux
  uniquement, styles locaux et attributs de largeur autorisés), `Referrer-Policy:
  no-referrer`, `Permissions-Policy`, `X-Frame-Options: DENY`,
  `X-Content-Type-Options: nosniff`, `Cache-Control: no-store` sur les réponses.
- **Mots de passe** : hachage BCrypt avec sel aléatoire ; aucun mot de passe en
  clair n'est stocké ni affiché. Seul le compte de démonstration est prérempli
  en profil `dev`.
- **Secrets** : `.env` est ignoré par Git ; `.env.example` ne contient que des
  valeurs d'exemple. L'historique Git ne contient aucun fichier `.env` ni aucun
  secret (vérifié sur tous les objets du dépôt lors de l'étape 13).

### Pages d'erreur

`ErreurController` remplace le contrôleur d'erreur par défaut sur `/error`.
Il sélectionne `error/403`, `error/404` ou `error/500` selon le statut de la
requête et applique le code HTTP correspondant, sans jamais exposer de trace,
de message d'exception, de timestamp ni d'URL interne.

### Calculs et données

- Les moyennes et rangs des bulletins sont centralisés dans `BulletinService`,
  réutilisé par les tableaux de bord élève et parent afin d'afficher les mêmes
  chiffres partout.
- Les tableaux de bord admin et enseignant s'appuient sur des requêtes JPQL
  agrégées à nombre constant de requêtes.
- Les notes et moyennes utilisent `BigDecimal` avec arrondi `HALF_UP`.
- Les données de démonstration sont générées uniquement en profil `dev`, avec
  une graine déterministe ; les tests utilisent MySQL 8.4 via Testcontainers.

### Rendu et ressources

- Thymeleaf avec fragments communs (`fragments/gabarit.html`) pour la sidebar,
  la topbar, les badges et avatars.
- Bootstrap 5.3.9, CSS, JavaScript et police Inter servis localement : aucun
  CDN, aucune requête externe.
- Le PDF des bulletins est généré avec openhtmltopdf à partir d'un gabarit
  dédié sans flexbox/grid, avec la police Inter embarquée.

## Profils et configuration

| Profil | Rôle |
|---|---|
| `dev` (défaut) | Démonstration locale, comptes et données de démo, date de démo `14/12/2026` |
| `test` | Tests automatisés, cache Thymeleaf, MySQL Testcontainers, démo désactivée |

Les variables sensibles viennent de l'environnement ou du fichier `.env` local :
`DB_PASSWORD`, `DB_ROOT_PASSWORD`, `DEMO_PASSWORD` et éventuellement
`SESSION_COOKIE_SECURE`.

## Tests et intégration continue

La stratégie de tests est détaillée dans `docs/rapport-tests.md` :

- tests unitaires avec Mockito et JUnit Jupiter ;
- tests de données `@DataJpaTest` sur MySQL Testcontainers ;
- tests web et sécurité `@WebMvcTest`/`MockMvc` ;
- tests d'intégration `@SpringBootTest` sur l'application complète ;
- contrôle de couverture JaCoCo lors de `mvn verify` (seuil 55 % de lignes).

Le workflow GitHub Actions `.github/workflows/ci.yml` prévoit JDK 21 et
`mvn -B verify`. Il n'a pas encore été exécuté sur GitHub faute de push.
