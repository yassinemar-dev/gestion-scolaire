# Routes et contrôle d'accès

Toutes les réponses HTML sont rendues par Thymeleaf. Les formulaires de
modification utilisent `POST` avec jeton CSRF. Une URL non autorisée pour un
rôle authentifié renvoie **403** ; un anonyme est redirigé vers `/login`.

## Routes publiques et authentification

| Méthode | URL | Accès | Rôle / contrôle |
|---|---|---|---|
| GET | `/` | Public | Redirige vers `/login` ou vers l'espace du rôle connecté |
| GET | `/login` | Public | Formulaire de connexion |
| POST | `/login` | Public + CSRF | Authentification Spring Security (`email`, `password`) |
| POST | `/deconnexion` | Authentifié + CSRF | Déconnexion, invalidation de session, cookie supprimé |
| GET | `/css/**`, `/js/**`, `/fonts/**`, `/vendor/**`, `/favicon.svg` | Public | Ressources statiques locales |
| GET | `/error` | Public | Page d'erreur propre (403, 404 ou 500) sans détail technique |

Après connexion, `Role.getAccueil()` redirige vers `/admin`, `/enseignant`,
`/eleve` ou `/parent`. En cas d'échec, redirection vers `/login?error` avec un
message générique.

## Tableaux de bord

| Méthode | URL | Rôle requis | Contrôle des données |
|---|---|---|---|
| GET | `/admin` | `ADMIN` | Toutes les données de l'établissement |
| GET | `/enseignant` | `ENSEIGNANT` | Uniquement les enseignements de l'enseignant connecté |
| GET | `/eleve` | `ELEVE` | Uniquement les données de l'élève connecté |
| GET | `/parent` | `PARENT` | Uniquement les enfants rattachés au parent connecté |

## Administration

| Méthode | URL | Rôle requis | Rôle / contrôle |
|---|---|---|---|
| GET | `/admin/eleves` | `ADMIN` | Liste, recherche, filtres classe/statut, pagination 10 |
| GET | `/admin/eleves/export` | `ADMIN` | Export CSV des résultats filtrés |
| GET | `/admin/eleves/nouveau` | `ADMIN` | Formulaire d'ajout |
| POST | `/admin/eleves` | `ADMIN` + CSRF | Ajout élève, parent et inscription `EN_ATTENTE` |
| GET | `/admin/eleves/{id}/modifier` | `ADMIN` | Formulaire de modification |
| POST | `/admin/eleves/{id}/modifier` | `ADMIN` + CSRF | Modification de l'élève et de son parent |
| GET | `/admin/inscriptions` | `ADMIN` | Page de validation/création d'inscription |
| POST | `/admin/inscriptions` | `ADMIN` + CSRF | Validation ou création d'inscription |
| GET | `/admin/notes` | `ADMIN` | Saisie des notes pour toutes les classes |
| POST | `/admin/notes` | `ADMIN` + CSRF | Enregistrement transactionnel des notes |
| GET | `/admin/bulletins` | `ADMIN` | Sélection paginée des bulletins |
| GET | `/admin/bulletins/{eleveId}` | `ADMIN` | Bulletin d'un élève |
| GET | `/admin/bulletins/{eleveId}/impression` | `ADMIN` | Page d'impression autonome |
| GET | `/admin/bulletins/{eleveId}/pdf` | `ADMIN` | Téléchargement PDF |

## Espace enseignant

| Méthode | URL | Rôle requis | Contrôle des données |
|---|---|---|---|
| GET | `/enseignant/notes` | `ENSEIGNANT` | Classes, matières et évaluations de l'enseignant connecté |
| POST | `/enseignant/notes` | `ENSEIGNANT` + CSRF | Vérification de l'enseignement, de l'évaluation et de chaque inscription |

L'enseignant ne peut choisir qu'une classe/matière de son périmètre ; toute
sélection forgée renvoie 403. Le contrôleur `SaisieNotesController` porte
également `@PreAuthorize("hasAnyRole('ADMIN','ENSEIGNANT')")`.

## Espace élève

| Méthode | URL | Rôle requis | Contrôle des données |
|---|---|---|---|
| GET | `/eleve/bulletins` | `ELEVE` | Bulletin de l'élève connecté uniquement |
| GET | `/eleve/bulletins/{eleveId}` | `ELEVE` | L'identifiant doit être celui de l'élève connecté, sinon 403 |
| GET | `/eleve/bulletins/{eleveId}/impression` | `ELEVE` | Même contrôle d'appartenance |
| GET | `/eleve/bulletins/{eleveId}/pdf` | `ELEVE` | Même contrôle d'appartenance |

## Espace parent

| Méthode | URL | Rôle requis | Contrôle des données |
|---|---|---|---|
| GET | `/parent/bulletins` | `PARENT` | Liste des bulletins de ses enfants |
| GET | `/parent/bulletins/{eleveId}` | `PARENT` | Lien `parent_eleve` obligatoire, sinon 403 |
| GET | `/parent/bulletins/{eleveId}/impression` | `PARENT` | Même contrôle d'appartenance |
| GET | `/parent/bulletins/{eleveId}/pdf` | `PARENT` | Même contrôle d'appartenance |

Un `ENSEIGNANT` reçoit 403 sur toutes les URL de bulletins. Les contrôleurs
`BulletinController`, `EleveController` et `InscriptionController` portent des
annotations `@PreAuthorize` en complément des règles d'URL.

## Réponses d'erreur

| Statut | Vue | Contenu |
|---|---|---|
| 403 | `error/403.html` | « Accès refusé » et lien retour, sans détail technique |
| 404 | `error/404.html` | « Page introuvable » et lien retour |
| 500 | `error/500.html` | « Erreur interne » et message générique |

`server.error.include-message=never` et `include-stacktrace=never` complètent
le contrôleur d'erreur `ErreurController` qui ne transmet ni message
d'exception, ni trace, ni URL interne.
