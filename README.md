# Application de Gestion Scolaire — Lycée Ibn Khaldoun, Rabat

Application web de gestion scolaire développée avec Java 21, Spring Boot 4.2.1,
Spring MVC, Thymeleaf, Spring Security, Spring Data JPA, Flyway et MySQL 8.

Ce dépôt est développé étape par étape à partir des 10 maquettes du dossier
`maquettes/`. Le plan et les décisions sont dans [`docs/plan.md`](docs/plan.md).

## État actuel : étape 2 — gabarit et écran de connexion

- Projet Maven Spring Boot configuré pour Java 21.
- Base MySQL 8 fournie par Docker Compose, profils `dev` et `test`.
- Gabarit Thymeleaf commun dans `fragments/gabarit.html` : head, sidebar, topbar,
  badges de statut et avatars à initiales.
- Écran 01 « Connexion » statique servi sur `/login` (la racine `/` y redirige).
- Bootstrap 5.3.9, CSS, JavaScript et police Inter servis localement (aucun CDN).
- Authentification non encore active : elle arrive à l'étape 3.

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

## Installation

1. Créer le fichier de configuration local à partir de l'exemple :

   ```bash
   cp .env.example .env
   ```

2. Renseigner les mots de passe dans `.env` (`DB_PASSWORD`, `DB_ROOT_PASSWORD`,
   `DEMO_PASSWORD`). Ce fichier ne doit jamais être commité.

3. Démarrer MySQL 8 :

   ```bash
   docker compose up -d
   docker compose ps
   ```

   Attendre que le service `db` soit `healthy`.

4. Compiler :

   ```bash
   mvn -q compile
   ```

5. Lancer l'application :

   ```bash
   mvn spring-boot:run
   ```

   L'application écoute sur `http://localhost:8080` (port défini par `SERVER_PORT`).
   Si le port 8080 est déjà occupé, par exemple par Docker Desktop, choisir `8081`
   dans `.env`.

6. Arrêter la base (les données sont conservées dans le volume Docker) :

   ```bash
   docker compose down
   ```

   Pour repartir d'une base vide : `docker compose down -v`.

## Écran de connexion (étape 2)

- URL : `http://localhost:8081/login` avec le `.env` local (ou `http://localhost:8080/login`
  avec le port par défaut).
- Aucun compte n'est encore actif : le bouton « Se connecter » est statique et
  n'effectue aucune authentification avant l'étape 3.
- En profil `dev`, la liste « Profil (démonstration) » préremplit uniquement l'adresse
  e-mail du compte de démonstration correspondant.
- En profil `test`, cette liste est masquée et l'adresse e-mail n'est pas préremplie.
- Le champ mot de passe reste vide : aucun mot de passe n'est écrit dans la page.

## Base de données

- Image : `mysql:8.4` (service `db` dans `compose.yaml`).
- Base : `gestion_scolaire`, utilisateur applicatif : `gs_user`.
- Les migrations Flyway seront ajoutées dans `src/main/resources/db/migration`.
- Accès rapide au client MySQL du conteneur :

  ```bash
  docker compose exec db sh -c 'mysql -u"$MYSQL_USER" -p"$MYSQL_PASSWORD" "$MYSQL_DATABASE"'
  ```

## Profils Spring

| Profil | Usage | Particularités |
|---|---|---|
| `dev` | Développement local (défaut) | Cache Thymeleaf désactivé, logs `DEBUG`, données de démo activées (à partir de l'étape 3/4), date de démo `14/12/2026`, année `2026-2027`, semestre 1 |
| `test` | Réservé à la future phase de tests | Cache activé, logs réduits, données de démo désactivées |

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

## Structure du projet

```text
gestion-scolaire/
├── compose.yaml              # MySQL 8
├── maquettes/                # 10 maquettes de référence
├── docs/                     # plan et documentation
├── src/main/java/com/gestionscolaire/
│   ├── GestionScolaireApplication.java
│   ├── config/SecurityConfig.java          # configuration temporaire étape 2
│   └── controller/ConnexionController.java # / et /login
├── src/main/resources/
│   ├── application.yml                     # configuration commune
│   ├── application-dev.yml                 # profil dev
│   ├── application-test.yml                # profil test
│   ├── db/migration/                       # migrations Flyway
│   ├── static/
│   │   ├── css/app.css                     # styles et gabarit
│   │   ├── js/app.js                       # préremplissage e-mail (démo)
│   │   ├── fonts/inter-latin-wght-normal.woff2
│   │   └── vendor/bootstrap/               # Bootstrap 5.3.9 local
│   └── templates/
│       ├── fragments/gabarit.html          # head, sidebar, topbar, badges, avatars
│       └── auth/connexion.html             # écran 01
├── .env.example                            # modèle de configuration locale
├── .gitignore
└── pom.xml
```

## Commandes utiles

```bash
mvn -q compile                 # compiler
mvn spring-boot:run            # lancer en profil dev
mvn -q -DskipTests package     # construire le jar
docker compose logs -f db      # logs MySQL
```
