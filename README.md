# Application de Gestion Scolaire — Lycée Ibn Khaldoun, Rabat

Application web de gestion scolaire développée avec Java 21, Spring Boot 4.2.1,
Spring MVC, Thymeleaf, Spring Security, Spring Data JPA, Flyway et MySQL 8.

Ce dépôt est développé étape par étape à partir des 10 maquettes du dossier
`maquettes/`. Le plan et les décisions sont dans [`docs/plan.md`](docs/plan.md).

Documentation détaillée : [`CONTRIBUTING.md`](CONTRIBUTING.md),
[`docs/architecture.md`](docs/architecture.md),
[`docs/routes.md`](docs/routes.md),
[`docs/database.md`](docs/database.md),
[`docs/schema.md`](docs/schema.md) et
[`docs/rapport-tests.md`](docs/rapport-tests.md).

## État actuel : étape 13 — finalisation

- Projet Maven Spring Boot configuré pour Java 21, MySQL 8 fourni par Docker Compose.
- Écran 01 relié à Spring Security (CSRF, rôles, déconnexion POST).
- Schéma complet : 17 tables métier avec clés étrangères et contraintes, migrations V1 à V3
  (voir [`docs/schema.md`](docs/schema.md)).
- Données de démonstration reproductibles en profil `dev` : 1 248 élèves, 74 enseignants,
  38 classes, 9 matières.
- Liste des élèves, ajout/modification, inscriptions admin.
- **Saisie des notes** (écran 07) : enseignant limité à ses classes et sa matière, admin
  sur toutes les classes, sélecteurs dépendants, coefficient d'évaluation en lecture seule,
  validation 0–20, compteur et moyenne provisoire en direct puis recalculés serveur,
  confirmation avant suppression/vidage, protection contre les doubles clics.
- **Bulletins scolaires** (écran 10) : moyennes pondérées en `BigDecimal` (`HALF_UP`),
  rang avec ex æquo, moyenne de classe et min–max hors `TRANSFERE`, absences et décision
  du conseil, accès par rôle contrôlé sur la page, le PDF et l’impression.
- Export PDF A4 sur une page avec openhtmltopdf et police Inter embarquée ; page
  d’impression dédiée sans menu ni barre du haut.
- **Tableau de bord administrateur** (écran 02) : indicateurs, effectifs par niveau,
  alertes et 4 dernières inscriptions calculés depuis la base, graphique HTML/CSS sans
  CDN, 7 requêtes SQL constantes.
- **Tableau de bord enseignant** (écran 06) : indicateurs, emploi du temps du jour,
  évaluations à saisir et progression de saisie par classe calculés depuis ses propres
  enseignements, lien direct vers la saisie des notes, 7 requêtes SQL pour le tableau
  de bord (9 au total avec le profil de la topbar).
- **Tableaux de bord élève et parent** (écrans 08 et 09) : moyenne et rang repris de
  `BulletinService`, absences, prochain devoir, dernières notes et emploi du jour
  calculés depuis la base ; accès limité aux données de l'élève ou aux enfants du parent.
- **Sécurité et finalisation (étape 13)** : revue de sécurité complète, cookie de
  session `HttpOnly; SameSite=Lax` (`Secure` en production), en-têtes
  CSP/Referrer/Permissions, pages d'erreur 403/404/500 propres sans détail technique,
  documentation d'installation et de contribution, workflow GitHub Actions (`mvn -B
  verify`, non exécuté tant qu'aucun push n'est effectué).
- **220 tests automatisés** (unitaires, données, web et sécurité, intégration) et
  couverture JaCoCo supérieure au seuil de 55 % — voir
  [`docs/rapport-tests.md`](docs/rapport-tests.md).
- Bootstrap 5.3.9, CSS, JavaScript et police Inter servis localement (aucun CDN).

## Prérequis

- JDK 21 ;
- Docker Desktop démarré ;
- Maven 3.9+ (ou le wrapper `./mvnw` fourni).

Avec Homebrew, le JDK 21 installé peut être utilisé sans modifier le JDK par défaut :

```bash
export JAVA_HOME="$(brew --prefix openjdk@21)/libexec/openjdk.jdk/Contents/Home"
export PATH="$JAVA_HOME/bin:$PATH"
java -version   # doit afficher 21
```

## Installation depuis zéro

1. Récupérer le dépôt et se placer dans le dossier du projet :

   ```bash
   git clone <url-du-depot> gestion-scolaire
   cd gestion-scolaire
   ```

2. Créer le fichier de configuration local à partir de l'exemple :

   ```bash
   cp .env.example .env
   ```

3. Renseigner les mots de passe dans `.env` (`DB_PASSWORD`, `DB_ROOT_PASSWORD`,
   `DEMO_PASSWORD`). Choisir éventuellement `SERVER_PORT` (8081 si 8080 est occupé)
   et `SESSION_COOKIE_SECURE=true` en production derrière HTTPS. Ce fichier ne doit
   jamais être commité ; les valeurs de `.env.example` sont des exemples à remplacer.
   Pour une instance de vérification, utiliser un `DB_NAME` distinct (par exemple
   `gestion_scolaire_clone`) afin de ne pas toucher à la base de démonstration.

4. Démarrer MySQL 8 :

   ```bash
   docker compose up -d
   docker compose ps
   ```

   Attendre que le service `db` soit `healthy`.

5. Vérifier la construction et les tests (optionnel mais recommandé) :

   ```bash
   ./mvnw -B verify
   ```

   Les tests de données et d'intégration démarrent leur propre MySQL 8.4
   Testcontainers : la base locale n'est pas utilisée. Si le wrapper n'est pas
   exécutable sous Windows, utiliser `mvnw.cmd -B verify`.

6. Compiler et lancer l'application :

   ```bash
   ./mvnw -q compile
   ./mvnw spring-boot:run
   ```

   L'application écoute sur `http://localhost:8080` (port défini par `SERVER_PORT`).
   Si le port 8080 est déjà occupé, par exemple par Docker Desktop, choisir `8081`
   dans `.env`. Au premier démarrage en profil `dev`, Flyway crée le schéma puis les
   comptes et données de démonstration sont insérés : attendre dans les logs
   `Comptes de démonstration créés` et `Données de démonstration créées` avant de se
   connecter.

7. Se connecter avec un compte de démonstration (voir ci-dessous), puis arrêter
   l'application (`Ctrl+C`) et la base si nécessaire :

   ```bash
   docker compose down
   ```

   Pour repartir d'une base vide : `docker compose down -v`.

## Sécurité (étapes 3 et 13)

- URL : `http://localhost:8081/login` avec le `.env` local (ou `http://localhost:8080/login`
  avec le port par défaut). La racine `/` redirige vers l'espace du rôle connecté.
- Le rôle vient uniquement de la table `utilisateur`. La liste « Profil (démonstration) »
  n'a pas de `name` et ne sert qu'à préremplir l'e-mail en profil `dev`.
- En profil `test`, cette liste est masquée et l'adresse e-mail n'est pas préremplie.
- Le champ mot de passe reste vide : aucun mot de passe n'est écrit dans la page.
- CSRF actif sur le formulaire de connexion et sur la déconnexion.
- Déconnexion : `POST /deconnexion` avec jeton CSRF (bouton « Se déconnecter » de la sidebar).
- En cas d'e-mail inconnu, de mauvais mot de passe ou de compte inactif, le même message
  générique est affiché : « E-mail ou mot de passe incorrect. ».
- **Autorisation** : contrôle par rôle sur les URL (`/admin/**`, `/enseignant/**`,
  `/eleve/**`, `/parent/**`) et contrôle d'appartenance côté service pour chaque
  donnée (enseignant limité à ses classes/matières, élève à son bulletin, parent à
  ses enfants, inscriptions d'une évaluation vérifiées une à une). Le détail est
  dans [`docs/routes.md`](docs/routes.md).
- **Cookie de session** : `JSESSIONID` avec `HttpOnly`, `SameSite=Lax`, durée de
  30 minutes ; `Secure` contrôlé par `SESSION_COOKIE_SECURE` (mettre `true` en
  production derrière HTTPS, `false` en HTTP local).
- **En-têtes HTTP** : `Content-Security-Policy` (scripts et ressources locales,
  `frame-ancestors 'none'`), `Referrer-Policy: no-referrer`, `Permissions-Policy`,
  `X-Frame-Options: DENY`, `X-Content-Type-Options: nosniff` et
  `Cache-Control: no-store`.
- **Pages d'erreur** : `/error` affiche des pages propres 403, 404 et 500 sans
  trace, message d'exception, timestamp ni URL interne (`server.error.include-message=never`,
  `include-stacktrace=never`).
- **Secrets** : `.env` est ignoré par Git et n'apparaît dans aucun commit ; aucun
  secret ni clé privée n'a été trouvé dans l'historique de toutes les branches.
  Ne jamais utiliser le profil `dev` ni les comptes de démonstration tels quels en
  production ; définir des mots de passe forts et un accès MySQL TLS.
- Revue de sécurité de l'étape 13 : trois problèmes corrigés en commits `fix:`
  séparés — cookie sans `SameSite`, en-têtes CSP/Referrer/Permissions incomplets,
  pages d'erreur par défaut exposant un JSON technique (`timestamp`, `path`).

### Comptes de démonstration (profil `dev`)

| Rôle | E-mail | Redirection après connexion |
|---|---|---|
| ADMIN | `n.chraibi@ibnkhaldoun.ma` | `/admin` |
| ENSEIGNANT | `k.alaoui@ibnkhaldoun.ma` | `/enseignant` |
| ELEVE | `l.benali@ibnkhaldoun.ma` | `/eleve` |
| PARENT | `k.benali@ibnkhaldoun.ma` | `/parent` |

Le mot de passe commun est la valeur de `DEMO_PASSWORD` dans le fichier `.env`
(non versionné). Les comptes sont créés au premier démarrage en profil `dev` si la
table `utilisateur` est vide. Après un changement de `DEMO_PASSWORD`, repartir d'une
base vide (`docker compose down -v`) pour régénérer les comptes.

## Données de démonstration (profil `dev`)

Générées au premier démarrage avec une graine fixe, elles sont insérées par lots et
ne sont jamais recréées si des élèves existent déjà. Pour les régénérer :
`docker compose down -v`, puis relancer l'application.

| Donnée | Valeur |
|---|---|
| Élèves | 1 248 |
| Enseignants | 74 |
| Classes | 38 (6 niveaux) |
| Effectifs par niveau | 1AC 210, 2AC 225, 3AC 198, TC 205, 1BAC 214, 2BAC 196 |
| 3AC-2 | 32 élèves |
| Matières / enseignements | 9 / 342 |
| Évaluations / notes | 685 / 22 395 |
| Absences au 14/12/2026 | 41 demi-journées |
| Séances | 684 |
| Appréciations / décisions | 11 232 / 1 248 |
| Comptes | 4 actifs, 2 563 inactifs (e-mail et mot de passe NULL) |

- Comptes actifs reliés : Karim Alaoui → enseignant 1, Lina Benali → élève 1,
  Khalid Benali → parent 1 (père de Lina et Adam), Nadia Chraibi → administratrice.
- Les 10 premiers élèves correspondent à la maquette 03 (noms, classes, codes Massar,
  parents, statuts). Adam Benali est en `1AC-1`.
- Bulletin de Lina : `443,50 / 31 = 14,31`, rang **4e / 32** en 3AC-2, 2 demi-journées
  d'absence. Bulletin d'Adam : **13,20**, rang **12e / 35** en 1AC-1, 1 demi-journée.
- Les données alimentent aussi les tableaux de bord : 12 notes manquantes en Physique-Chimie
  2AC-1, 3 dossiers sans parent, 3 évaluations incomplètes pour Karim (2AC-3 13/33,
  3AC-2 24/32, TC-3 0/29), prochain devoir le mardi 15 décembre, emplois du temps du lundi.

## Liste des élèves (étape 5)

- URL : `http://localhost:8081/admin/eleves` (accès `ADMIN` uniquement ; les autres
  rôles reçoivent un 403 et les anonymes sont redirigés vers `/login`).
- Recherche sur nom, prénom ou code Massar ; filtres classe et statut cumulables ;
  pagination de 10 lignes effectuée en base (`LIMIT`), sans requête N+1.
- Ordre par identifiant croissant : les 10 élèves de la maquette 03 apparaissent en
  premier, dans le même ordre.
- Recherche globale de la topbar admin : elle soumet `/admin/eleves?q=...`.
- Export : `GET /admin/eleves/export` avec les mêmes filtres, sur tous les résultats
  filtrés (pas seulement la page courante). Le CSV est en UTF-8 avec BOM, séparé par
  des points-virgules, et les cellules commençant par `=`, `+`, `-`, `@`, tabulation
  ou retour chariot sont préfixées par une apostrophe.
- « Ajouter un élève » ouvre `/admin/eleves/nouveau` ; « Modifier » ouvre
  `/admin/eleves/{id}/modifier`.

## Ajout et modification d'un élève (étape 6)

- Accès réservé à l'admin (`/admin/eleves/nouveau`, `/admin/eleves/{id}/modifier`).
- **Ajout** : dans une seule transaction, crée le compte inactif de l'élève, l'élève,
  le parent (ou réutilise un parent existant) avec son compte inactif si besoin, le lien
  `parent_eleve` et l'inscription `EN_ATTENTE` pour l'année active à la date de démo.
- **Parent** : si l'e-mail existe déjà pour un parent, il est réutilisé sans modifier
  son nom et le formulaire l'indique. Si l'e-mail appartient à un compte d'un autre rôle,
  une erreur est affichée.
- **Modification** : met à jour l'identité de l'élève, son compte lié, son parent et
  éventuellement la classe de l'inscription active. Le statut et la date d'inscription
  ne changent jamais. Changer le parent d'un élève ne modifie pas celui de ses frères
  et sœurs : seul le lien `parent_eleve` de cet élève est déplacé.
- Le changement de classe est refusé avec un message clair si l'inscription possède
  déjà au moins une note.
- Validations serveur : champs obligatoires, Code Massar (1 lettre + 9 chiffres,
  unicité), date de naissance au format `jj/mm/aaaa` et dans le passé, e-mail valide,
  classe existante, de l'année active et du niveau choisi.
- En cas d'erreur, le formulaire conserve les valeurs saisies et affiche les messages
  en français. En cas de succès, redirection vers la liste filtrée sur le code Massar
  avec message de confirmation.

## Inscriptions (étape 7)

- URL : `http://localhost:8081/admin/inscriptions`, réservée à l'admin.
- L'année scolaire est choisie en premier ; sa modification recharge la page avec les
  classes et les élèves inscriptibles pour cette année.
- La liste « Élève » ne contient que les élèves sans inscription pour l'année ou dont
  l'inscription est `EN_ATTENTE` ou `INCOMPLET` (jamais `VALIDEE` ni `TRANSFERE`).
  Chaque option affiche prénom, nom et code Massar ; un champ de recherche local filtre
  la liste (insensible à la casse et aux accents).
- Règles serveur à la validation :
  - `EN_ATTENTE` → `VALIDEE` avec la classe sélectionnée ;
  - aucune inscription → création d'une inscription `VALIDEE` ;
  - `INCOMPLET` → validation uniquement si un parent est rattaché, sinon message clair ;
  - `VALIDEE` ou `TRANSFERE` → refus, même en cas de requête forgée ;
  - changement de classe refusé si l'inscription possède déjà des notes ;
  - la classe doit exister et appartenir à l'année choisie ;
  - `date_inscription` est fixée à la date de démo (`14/12/2026`).
- Double clic : un verrou pessimiste sur l'élève sérialise les requêtes simultanées ;
  la seconde est refusée proprement, sans doublon et sans erreur 500.
- « Inscriptions récentes » affiche les 5 dernières inscriptions calculées depuis la
  base, triées par date décroissante puis par identifiant croissant.

## Saisie des notes (étape 8)

- URLs : `/enseignant/notes` pour un enseignant, `/admin/notes` pour l'admin.
  Un enseignant ne voit que ses classes et sa matière ; l'admin voit toutes les classes.
- Sélecteurs dépendants Classe → Matière → Évaluation (chargés depuis la base), avec le
  coefficient de l'évaluation en lecture seule.
- La liste affiche tous les élèves inscrits dans la classe pour l'année active, sauf les
  `TRANSFERE`. Chaque ligne indique l'élève, son code Massar et un champ Note / 20.
- Saisie acceptée : 0 à 20, virgule ou point, 2 décimales maximum. Un champ vide signifie
  « non saisi » ; vider une note existante la supprime.
- En cas de valeur invalide : aucune note n'est enregistrée, toutes les saisies restent
  affichées, le champ fautif est signalé et un message global l'indique.
- Compteur `X notes saisies sur N · moyenne provisoire …` mis à jour en direct, puis
  recalculé par le serveur après enregistrement.
- JavaScript : confirmation avant de changer de sélection avec des notes non enregistrées,
  confirmation avant d'enregistrer si une note existante a été vidée.
- Contrôles serveur : évaluation, enseignement, classe, matière et chaque inscription
  (403 en cas de requête forgée). Enregistrement transactionnel avec verrou pessimiste
  sur l'évaluation pour éviter tout doublon en cas de double clic.

## Bulletins (étape 9)

- URLs :
  - élève : `/eleve/bulletins` (son bulletin uniquement) et `/eleve/bulletins/{eleveId}` ;
  - parent : `/parent/bulletins` (liste de ses enfants), `/parent/bulletins/{eleveId}` ;
  - admin : `/admin/bulletins` (sélection paginée et recherche par nom, prénom ou code
    Massar), `/admin/bulletins/{eleveId}` ;
  - chaque page possède `/pdf` (téléchargement) et `/impression` (page dédiée).
- Un `ENSEIGNANT` reçoit un **403** sur toutes les URL de bulletins. Un élève ou un parent
  qui modifie l'identifiant dans l'URL reçoit **403** sur la page, le PDF et l'impression.
- Calculs serveur en `BigDecimal` avec arrondi `HALF_UP` :
  - moyenne de matière = somme `note × coefficient de l'évaluation` / somme des
    coefficients des évaluations renseignées ; une note absente est ignorée, jamais
    comptée 0 ;
  - moyenne générale = somme `moyenne de matière × coefficient de la matière` / somme des
    coefficients des matières renseignées ;
  - si une matière n'a aucune note, sa moyenne affiche `–` et la mention
    « Moyenne provisoire » apparaît sur la ligne et dans la synthèse ;
  - rang, moyenne de classe et min–max sont calculés sur les élèves de la classe hors
    `TRANSFERE` ; les ex æquo reçoivent le même rang ;
  - absences comptées sur l'année active, appréciations et décision du conseil lues en base.
- Les données de la classe sont chargées par requêtes groupées : 9 requêtes SQL pour un
  bulletin consulté par l'admin, 10 pour un élève ou un parent (contrôle d'appartenance),
  quel que soit le nombre d'élèves ou de matières.
- PDF : openhtmltopdf, gabarit dédié sans flexbox ni grid, police Inter TTF embarquée,
  accents corrects, une seule page A4, nom de fichier clair du type
  `bulletin-3AC-2-Lina-Benali-2026-2027-S1.pdf`.
- « Imprimer » ouvre une page autonome contenant uniquement le bulletin, sans sidebar ni
  topbar, et lance l'impression navigateur (une page A4).
- La barre du haut affiche « Enseignant · Maths » pour Karim Alaoui (matière déduite de
  ses enseignements, « Mathématiques » abrégé en « Maths »).

## Tableau de bord administrateur (étape 10)

- URL : `/admin`, réservée au rôle `ADMIN`.
- Indicateurs calculés à partir de la base : élèves inscrits (`1 248`), enseignants (`74`),
  classes (`38`) et nombre de niveaux (`6`), absences à la date de démo (`41`, soit
  `3,3 % des élèves`).
- Effectifs par niveau (`1AC 210`, `2AC 225`, `3AC 198`, `TC 205`, `1BAC 214`, `2BAC 196`)
  affichés dans un graphique en barres HTML/CSS sans JavaScript ni CDN ; le niveau `3AC`
  est mis en évidence en orange comme sur la maquette.
- Alertes calculées depuis la base :
  - évaluation la plus récente (antérieure ou égale à la date de démo, semestre actif)
    ayant des notes manquantes hors `TRANSFERE` : « 12 notes manquantes en Physique-Chimie,
    2AC-1 » ;
  - inscriptions actives sans parent associé : « 3 dossiers sans parent associé » ;
  - clôture de la saisie lue dans `app.demo.cloture-saisie-notes` : « Clôture de la saisie
    des notes le 23 janvier ».
- Les 4 dernières inscriptions sont chargées par date décroissante puis identifiant
  croissant ; le statut `INCOMPLET` y est libellé « Dossier incomplet » (l’écran
  Inscriptions conserve « Incomplet »).
- Liens : « Voir les élèves » → `/admin/eleves`, « + Nouvelle inscription » →
  `/admin/inscriptions`, « Tout voir » → `/admin/inscriptions`.
- **Comparaison des élèves avec 2025-2026** : la base ne contient qu’une seule année
  scolaire. L’effectif de démonstration `1212` est donc une **valeur de démo** déclarée
  uniquement dans `application-dev.yml` :
  `app.demo.effectif-2025-2026: 1212`. Elle produit « +36 par rapport à 2025-2026 ».
  Si la propriété est absente, vide ou invalide, la comparaison est masquée.
- 7 requêtes SQL constantes pour `GET /admin` (année active, enseignants, classes et
  effectifs par niveau, absences, évaluation avec notes manquantes, inscriptions sans
  parent, 4 dernières inscriptions) : aucune requête par niveau ou par ligne.

## Tableau de bord enseignant (étape 11)

- URL : `/enseignant`, réservée au rôle `ENSEIGNANT` (403 pour les autres rôles).
  Seules les classes, matières, évaluations et séances de l'enseignant connecté pour
  l'année active sont chargées ; aucune donnée d'un autre enseignant n'est lue.
- En-tête : « Bonjour » suivi du prénom et sous-titre `Lundi 14 décembre 2026 ·
  Mathématiques` (date de démo et matières de l'enseignant).
- Indicateurs calculés à partir de la base :
  - **Mes classes** : `4` avec la liste `3AC-2, 2AC-1, 2AC-3, TC-3` ;
  - **Élèves suivis** : `128`, somme des effectifs non `TRANSFERE` de ses classes ;
  - **Évaluations à saisir** : `3`, toutes les évaluations dont la date est antérieure ou
    égale à la date de démo et dont les notes sont incomplètes (une évaluation par
    classe), avec le sous-titre rouge `Devoir n°2 en cours` ;
  - **Moyenne générale** : `12,3`, moyenne des notes de la dernière évaluation de chaque
    classe. La tendance comparée à l'évaluation précédente porte sur les **mêmes élèves**
    (ceux qui ont une note aux deux évaluations, appariés par inscription) : `Stable vs
    devoir n°1` en démo, les 71 élèves notés aux deux devoirs ayant la même moyenne
    (`12,33`). L'indication reste `–` sans note, ou exprime la hausse/baisse/stable
    arrondie à une décimale.
- **Emploi du temps du jour** : séances de l'enseignant pour le jour de la date de démo
  (`Lundi`), triées par heure de début : `08:30–09:30` 3AC-2 Salle 12,
  `10:30–12:30` 2AC-1 Salle 07, `14:30–15:30` TC-3 Salle 21.
- **Saisie des notes – Devoir n°2** : pour chaque classe, notes saisies / effectif et
  barre de progression colorée (100 % vert, 50–99 % teal, 1–49 % orange, 0 % piste vide).
  En démo, dans l'ordre de la maquette 06 : 3AC-2 `24/32`, 2AC-1 `34/34`, 2AC-3 `13/33`,
  TC-3 `0/29`. Cet ordre est configuré pour la démo par
  `app.demo.ordre-classes-enseignant: "3AC-2,2AC-1,2AC-3,TC-3"` ; sans cette propriété,
  les classes sont ajoutées par ordre alphabétique.
- Le lien **Saisir** cible la dernière évaluation incomplète la plus avancée :
  `/enseignant/notes?classe=15&matiere=1&evaluation=254` (3AC-2, Mathématiques,
  Devoir n°2).
- Écarts avec la maquette 06 : `3` évaluations à saisir au lieu de `2` (exigence
  explicite), moyenne `12,3` calculée depuis les notes réelles au lieu de `12,9`,
  recherche globale absente de la topbar enseignant selon la règle existante.
- 7 requêtes SQL pour le tableau de bord, 9 au total pour `GET /enseignant` avec les
  2 requêtes du profil de la topbar ; aucune requête par classe ou par séance. Les notes
  de l'enseignant sont chargées en une requête détaillée par évaluation et inscription,
  ce qui permet d'apparier exactement les élèves dans la tendance.

## Tableaux de bord élève et parent (étape 12)

- URLs : `/eleve` (rôle `ELEVE`) et `/parent` (rôle `PARENT`) ; les autres rôles
  reçoivent un **403**. L'élève ne voit que ses données, le parent uniquement ses enfants.
- **Moyenne et rang** : les deux tableaux de bord réutilisent `BulletinService` et
  affichent les mêmes chiffres que le bulletin scolaire — Lina `14,31`, `4e / 32` ;
  Adam `13,20`, `12e / 35`.
- **Tableau de bord élève** (écran 08) :
  - barre du haut `Élève · 3AC-2` (classe active déduite de l'inscription de l'année) ;
  - en-tête `Bonjour Lina`, sous-titre `3AC-2 · Massar R132056718` et bouton
    **Voir mon bulletin** → `/eleve/bulletins` ;
  - 4 indicateurs : moyenne générale `14,31` (`Semestre 1`), rang `4e / 32` avec
    l'évolution `▲ 2 places`, absences `2` (`demi-journées, dont 1 justifiée`) et
    prochain devoir `Physique-Chimie` le `mardi 15 décembre` ;
  - `Dernières notes` : 4 dernières notes du semestre (Mathématiques 16, Physique-Chimie
    15, Français 13,5, Histoire-Géographie 9,5) avec pastilles colorées ;
  - `Aujourd'hui` : 4 séances du lundi (`08:30` Mathématiques · Salle 12, `09:30`
    Français · Salle 12, `10:30` Anglais · Salle 05, `14:30` Sciences de la vie et de la
    Terre · Labo 2).
  - **Évolution du rang** : aucun classement précédent n'existe en base. Le rang précédent
    de Lina (`6`) est une **valeur de démo** déclarée dans `application-dev.yml` :
    `app.demo.rang-precedent: 6`. Elle produit `▲ 2 places` ; si la propriété est absente,
    vide ou invalide, l'indication est masquée.
- **Tableau de bord parent** (écran 09) :
  - en-tête `Bonjour M. Benali`, sous-titre `Suivi de vos enfants · Semestre 1` ;
  - une carte par enfant (triée par identifiant) : avatar à initiales **blanches**
    (Lina `LB` vert, Adam `AB` sarcelle), classe et cycle (`3AC-2 · Collège`,
    `1AC-1 · Collège`), moyenne sur 20, rang (`Rang 4e sur 32`, `Rang 12e sur 35`) et
    absence non justifiée calculée depuis la base (`1 absence non justifiée` chacun) ;
  - `Dernières notes de Lina` : les 3 dernières notes de Lina avec date
    (Mathématiques 16 le 10 déc., Physique-Chimie 15 le 9 déc., Français 13,5 le 8 déc.) ;
  - lien **Ouvrir le bulletin** → `/parent/bulletins/{eleveId}` de l'enfant concerné.
- Calculs depuis la base : absences et absences justifiées de l'année active, prochaine
  évaluation après la date de démo dans la classe de l'élève, dernières notes du semestre
  hors `TRANSFERE`, séances du jour de l'élève (`LUNDI` pour le 14/12/2026).
- Écarts avec les maquettes : recherche globale absente des topbars élève et parent
  (règle existante : réservée à l'admin), moyenne de Lina `14,31` au lieu de `14,50`,
  nom complet `Physique-Chimie` et `Sciences de la vie et de la Terre` issu de la base,
  Adam en `1AC-1 · Collège` (et non `6AEP-3 · Primaire`), troisième note du parent
  `Français` (dernière note réelle) et absence non justifiée affichée pour chaque enfant
  (la base en contient une pour Lina et une pour Adam).

## Pages d'erreur et intégration continue (étape 13)

- `ErreurController` gère `/error` et rend :
  - `error/403.html` — « Accès refusé » pour un rôle non autorisé ou une donnée
    interdite ;
  - `error/404.html` — « Page introuvable » ;
  - `error/500.html` — « Erreur interne » avec message générique.
- Les pages réutilisent le logo, la feuille de style locale et des liens de retour
  (accueil ou connexion), sans sidebar ni détail technique. Le code HTTP est conservé
  (403, 404 ou 500).
- Workflow GitHub Actions : [`.github/workflows/ci.yml`](.github/workflows/ci.yml)
  installe le JDK 21 (Temurin) et exécute `mvn -B verify` (compilation, tests
  unitaires/données/web/intégration et contrôle JaCoCo).
  **Il n'a pas encore été exécuté** : aucun exécution GitHub Actions n'aura lieu tant
  qu'aucun `git push` n'est effectué.
- Vérification de l'installation depuis un clone neuf réalisée dans un dossier
  temporaire avec une base MySQL séparée, sans modification de la base de démo.

## Base de données

- Image : `mysql:8.4` (service `db` dans `compose.yaml`).
- Base : `gestion_scolaire`, utilisateur applicatif : `gs_user`.
- Documentation détaillée : [`docs/database.md`](docs/database.md) et
  [`docs/schema.md`](docs/schema.md) (diagramme et contraintes).
- Migrations Flyway dans `src/main/resources/db/migration` :
  - `V1__creation_utilisateur.sql` : table `utilisateur` (e-mail et mot de passe NULL
    autorisés pour les comptes inactifs, e-mail unique, rôle, champ `actif`).
  - `V2__schema_complet.sql` : les 16 autres tables, clés étrangères et contraintes.
  - `V3__complements_mld.sql` : `eleve.adresse`, `parent.telephone`,
    `enseignant.specialite` (colonnes NULL, non affichées dans les écrans).
- Schéma détaillé : [`docs/schema.md`](docs/schema.md) ; guide d'exploitation,
  requêtes et bases séparées : [`docs/database.md`](docs/database.md).
- Accès rapide au client MySQL du conteneur :

  ```bash
  docker compose exec db sh -c 'mysql -u"$MYSQL_USER" -p"$MYSQL_PASSWORD" "$MYSQL_DATABASE"'
  ```

## Profils Spring

| Profil | Usage | Particularités |
|---|---|---|
| `dev` | Développement local (défaut) | Cache Thymeleaf désactivé, logs `DEBUG`, comptes et données de démo créés, date de démo `14/12/2026`, année `2026-2027`, semestre 1, effectif de démo 2025-2026 `1212`, ordre des classes enseignant de la maquette 06, rang précédent de Lina `6` |
| `test` | Tests automatisés (`mvn verify`) | Cache activé, logs réduits, données de démo désactivées, MySQL 8.4 Testcontainers |

Pour changer de profil : `SPRING_PROFILES_ACTIVE=test mvn spring-boot:run`.

## Variables d'environnement

| Variable | Rôle | Exemple |
|---|---|---|
| `DB_HOST` | Hôte MySQL | `localhost` |
| `DB_PORT` | Port MySQL | `3306` |
| `DB_NAME` | Nom de la base | `gestion_scolaire` |
| `DB_USER` | Utilisateur applicatif | `gs_user` |
| `DB_PASSWORD` | Mot de passe applicatif | à définir dans `.env` |
| `DB_ROOT_PASSWORD` | Mot de passe root MySQL | à définir dans `.env` |
| `DEMO_PASSWORD` | Mot de passe des comptes de démo | à définir dans `.env` |
| `SERVER_PORT` | Port HTTP de l'application | `8080` |
| `SESSION_COOKIE_SECURE` | Ajoute `Secure` au cookie de session (à activer derrière HTTPS) | `false` en local, `true` en production |

## Structure du projet

```text
gestion-scolaire/
├── .github/workflows/ci.yml  # GitHub Actions : JDK 21 + mvn -B verify
├── compose.yaml              # MySQL 8
├── maquettes/                # 10 maquettes de référence
├── docs/                     # plan, architecture, routes, base, schéma, tests
├── CONTRIBUTING.md           # règles de contribution
├── src/main/java/com/gestionscolaire/
│   ├── GestionScolaireApplication.java
│   ├── config/
│   │   ├── SecurityConfig.java             # URL, login, logout, BCrypt, en-têtes
│   │   ├── ComptesDemoInitializer.java     # 4 comptes de démo (profil dev)
│   │   └── DonneesDemoInitializer.java     # données de démo reproductibles
│   ├── controller/
│   │   ├── ConnexionController.java        # / et /login
│   │   ├── ErreurController.java           # pages 403, 404 et 500
│   │   ├── TableauDeBordController.java    # tableaux de bord admin, enseignant, élève et parent
│   │   ├── EleveController.java            # liste, export, ajout, modification
│   │   ├── InscriptionController.java      # /admin/inscriptions
│   │   ├── SaisieNotesController.java      # /enseignant/notes et /admin/notes
│   │   └── BulletinController.java         # bulletins, PDF et impression
│   ├── dto/
│   │   ├── EleveListeDto.java               # lignes de la liste
│   │   ├── EleveFormulaireDto.java          # formulaire validé (écran 04)
│   │   ├── BulletinDto.java                 # bulletin calculé (écran 10)
│   │   └── ...                              # filtres, pagination, profil, inscriptions
│   ├── entity/                             # 16 entités JPA + enums métier
│   ├── exception/RegleMetierException.java # erreurs métier affichées au formulaire
│   ├── mapper/EleveMapper.java             # MapStruct vers EleveListeDto
│   ├── repository/                         # 16 repositories Spring Data
│   └── service/
│       ├── ComptePrincipal.java
│       ├── UtilisateurDetailsService.java
│       ├── ProfilConnecteService.java
│       ├── EleveService.java                # liste, ajout, modification
│       ├── InscriptionService.java          # validation et création d'inscriptions
│       ├── SaisieNotesService.java          # sélection, validation et enregistrement
│       ├── BulletinService.java             # calculs, classement et contrôle d'accès
│       ├── BulletinPdfService.java          # rendu PDF A4 avec openhtmltopdf
│       ├── DashboardAdminService.java       # calculs du tableau de bord admin
│       ├── DashboardEnseignantService.java  # calculs du tableau de bord enseignant
│       ├── DashboardEleveService.java       # calculs du tableau de bord élève
│       ├── DashboardParentService.java      # calculs du tableau de bord parent
│       ├── DashboardNotes.java              # mise en forme des dernières notes
│       ├── DashboardAbsences.java           # comptage des absences par élève
│       └── CsvElevesService.java            # export CSV sécurisé
├── src/main/resources/
│   ├── application.yml                     # configuration commune
│   ├── application-dev.yml                 # profil dev
│   ├── application-test.yml                # profil test
│   ├── db/migration/
│   │   ├── V1__creation_utilisateur.sql
│   │   ├── V2__schema_complet.sql
│   │   └── V3__complements_mld.sql
│   ├── static/
│   │   ├── css/app.css                     # styles et gabarit
│   │   ├── js/app.js                       # préremplissage e-mail (démo), impression
│   │   ├── fonts/inter-latin-wght-normal.woff2
│   │   ├── fonts/Inter-Regular.ttf          # PDF (Inter statique, licence OFL)
│   │   ├── fonts/Inter-SemiBold.ttf
│   │   ├── fonts/Inter-Bold.ttf
│   │   └── vendor/bootstrap/               # Bootstrap 5.3.9 local
│   └── templates/
│       ├── fragments/gabarit.html          # head, sidebar, topbar, badges, avatars
│       ├── auth/connexion.html             # écran 01
│       ├── admin/eleves/liste.html         # écran 03
│       ├── admin/eleves/formulaire.html    # écran 04 (ajout et modification)
│       ├── admin/inscriptions/index.html   # écran 05
│       ├── admin/tableau-de-bord.html      # écran 02
│       ├── enseignant/tableau-de-bord.html # écran 06
│       ├── eleve/tableau-de-bord.html      # écran 08
│       ├── parent/tableau-de-bord.html     # écran 09
│       ├── notes/saisie.html               # écran 07
│       ├── bulletins/bulletin.html         # écran 10
│       ├── bulletins/admin-selection.html  # sélection admin + recherche
│       ├── bulletins/parent-selection.html # enfants du parent
│       ├── bulletins/document.html         # PDF et page d'impression A4
│       └── error/
│           ├── 403.html                    # accès refusé
│           ├── 404.html                    # page introuvable
│           ├── 500.html                    # erreur interne
│           └── fragments.html              # carte d'erreur commune
├── .env.example                            # modèle de configuration locale
├── .gitignore
└── pom.xml
```

## Commandes utiles

```bash
./mvnw -q compile              # compiler
./mvnw spring-boot:run         # lancer en profil dev
./mvnw -B verify               # tests + couverture JaCoCo (seuil 55 %)
./mvnw -q -DskipTests package  # construire le jar
docker compose logs -f db      # logs MySQL
```
