# Contribuer au projet

Merci de contribuer à l'application de gestion scolaire du Lycée Ibn Khaldoun.
Ce document décrit les règles de travail, de qualité et de sécurité du dépôt.

## Prérequis

- JDK 21 ;
- Docker Desktop démarré (MySQL 8.4 et Testcontainers) ;
- Maven 3.9+ ou le wrapper fourni (`./mvnw`, `mvnw.cmd` sous Windows) ;
- aucun secret ne doit être créé dans un fichier versionné : utiliser `.env`
  local, copié depuis `.env.example` et ignoré par Git.

## Mise en route

```bash
cp .env.example .env
# renseigner DB_PASSWORD, DB_ROOT_PASSWORD et DEMO_PASSWORD dans .env
docker compose up -d
./mvnw -B verify
./mvnw spring-boot:run
```

L'application écoute par défaut sur `http://localhost:8080` (ou `SERVER_PORT`
défini dans `.env`). La base de démonstration n'est utilisée que par le profil
`dev` ; les tests utilisent MySQL Testcontainers et ne doivent jamais toucher
la base locale de démonstration.

## Branches et commits

- Une branche par étape ou correctif : `feature/<sujet>` ou `fix/<sujet>`.
- Les messages de commit sont rédigés en français, sans accents dans le sujet,
  avec un préfixe : `feat:`, `fix:`, `test:`, `docs:`, `chore:`.
- Un correctif de sécurité ou de comportement est isolé dans un commit `fix:`
  distinct.
- Les branches sont fusionnées dans `main` avec `--no-ff`.
- Ne jamais pousser de secret, de fichier `.env`, de identifiants réels ou de
  données personnelles réelles. `.env.example` ne contient que des exemples.

## Règles d'architecture

- Respecter le flux `controller → service → repository` ; les contrôleurs ne
  manipulent que des DTO et des vues Thymeleaf.
- Les règles métier et les contrôles d'appartenance sont côté service, jamais
  uniquement côté template ou JavaScript.
- Les montants (notes, moyennes) restent en `BigDecimal` avec arrondi maîtrisé.
- Toute nouvelle page doit réutiliser le gabarit `fragments/gabarit.html` et
  les styles locaux (aucun CDN).
- Les libellés affichés sont en français.

## Sécurité

- Toute URL doit être protégée par rôle dans `SecurityConfig` et, pour les
  accès à une donnée, par un contrôle serveur (`@PreAuthorize` et/ou service).
- Les formulaires HTTP de modification sont en `POST` et soumis au CSRF.
- Ne jamais désactiver la protection CSRF ni les en-têtes de sécurité sans
  justification documentée.
- Les erreurs affichées à l'utilisateur ne doivent contenir ni trace technique,
  ni message d'exception, ni URL interne.
- Ne pas commiter de mot de passe, clé, jeton ou URL de connexion complète.
- Signaler tout doute de sécurité dans l'issue ou la revue avant fusion.

## Tests et vérification

Avant chaque fusion, exécuter :

```bash
./mvnw clean verify
```

Cette commande lance :

- les tests unitaires (`*ServiceTest`, `SecurityConfigTest`, etc.) ;
- les tests de données (`DonneesJpaTest`, MySQL 8.4 Testcontainers) ;
- les tests web et de sécurité (`WebEtSecuriteTest`, `MockMvc`) ;
- les tests d'intégration (`IntegrationTest`, `@SpringBootTest`) ;
- le contrôle de couverture JaCoCo (seuil minimal de 55 % de lignes).

Ajouter ou adapter les tests à chaque évolution et mettre à jour
[`docs/rapport-tests.md`](docs/rapport-tests.md) avec les chiffres réels.

Le workflow GitHub Actions `.github/workflows/ci.yml` exécute `mvn -B verify`
sur JDK 21. Il n'a pas encore été exécuté sur GitHub tant qu'aucun push n'a été
effectué.

## Documentation

- Mettre à jour `README.md` et `docs/plan.md` pour toute décision structurante.
- `docs/architecture.md` décrit les couches et les choix techniques.
- `docs/routes.md` inventorie les URL, rôles et contrôles d'accès.
- `docs/database.md` et `docs/schema.md` décrivent le schéma et les migrations.
- Vérifier les liens et la cohérence des chiffres avant de commiter.
