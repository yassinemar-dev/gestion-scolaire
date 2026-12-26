# Mission
Tu es un développeur Java senior. Développe l'« Application de Gestion Scolaire » (Lycée Ibn Khaldoun, Rabat) à partir des 10 maquettes du dossier `maquettes/`. C'est un projet étudiant (groupe de 5) que je dois montrer et expliquer à mon professeur : code simple, lisible, sans sur-ingénierie.

# Règles de travail (obligatoires)
1. Avant tout : ouvre et regarde les 10 images, inspecte le dossier (du code existe peut-être déjà, ne l'écrase pas sans demander), puis propose ton plan. Ne code rien avant mon « OK ». Si tu ne peux pas lire les images, dis-le et arrête-toi.
2. UNE SEULE étape à la fois. À la fin de chaque étape : compile (`mvn -q compile`), lance l'application, vérifie, commite, puis ARRÊTE-TOI et attends « suivant ».
3. À chaque fin d'étape, donne en français simple : ce qui a été fait, les fichiers importants, comment le montrer dans le navigateur (URL + compte), et 3 questions que le professeur pourrait poser avec leurs réponses.
4. N'ajoute aucun écran ni fonctionnalité hors maquettes. En cas de doute, pose la question.
5. N'affirme jamais qu'une chose fonctionne sans l'avoir exécutée.

# Stack
Java 21, dernière version stable de Spring Boot compatible (Spring Initializr), Maven, Spring MVC + Thymeleaf, Bootstrap 5, HTML/CSS/JS, Spring Security, Bean Validation, Spring Data JPA/Hibernate, Flyway, MySQL 8 (Docker Compose, ou XAMPP si Docker est absent), openhtmltopdf pour le PDF.
Pas de frontend séparé, pas d'API REST. Les tests viendront après, dans une phase séparée.

# Architecture
`com.gestionscolaire` : config, controller, service, repository, entity, dto, mapper (MapStruct), exception.
controller → service → repository uniquement (un contrôleur n'appelle jamais un repository). Les vues reçoivent des DTO, pas des entités. Erreurs gérées par @ControllerAdvice, logs avec SLF4J, profils dev et test.

# Design (fidélité aux maquettes)
- Sidebar #102B3E, action/menu actif #0D7C87, logo « IK » #EEA400, fond #F1F5F8, cartes blanches à bords arrondis, police Inter (fichiers servis en local).
- Un seul gabarit Thymeleaf (fragments sidebar, topbar, badges de statut, avatars à initiales blanches).
- Textes en français, identiques aux maquettes. Dates en jj/mm/aaaa ou « 14 déc. 2026 ». Notes avec virgule (13,5) à l'affichage et en saisie.
- Lisible sur un écran de portable.

# Rôles, menus et écrans
| Rôle | Menu | Maquettes |
|---|---|---|
| Public | — | 01 connexion |
| ADMIN | Tableau de bord, Élèves, Inscriptions, Notes, Bulletins | 02, 03, 04, 05 (07 et 10 réutilisées) |
| ENSEIGNANT | Tableau de bord, Saisie des notes | 06, 07 |
| ELEVE | Tableau de bord, Mon bulletin | 08, 10 |
| PARENT | Tableau de bord, Bulletins | 09, 10 |

Admin « Notes » réutilise l'écran 07 (toutes les classes). Admin et parent « Bulletins » : choisir l'élève, puis afficher l'écran 10.
Connexion : le rôle vient du compte en base. La liste « Profil (démonstration) » n'existe qu'en profil dev et sert seulement à préremplir l'e-mail d'un compte de démo.

# Base de données (Flyway)
Reprendre les 12 entités de la conception : utilisateur, eleve, parent, enseignant, classe, matiere, annee_scolaire, inscription, enseignement, note, absence, message, plus la table parent_eleve. `message` est créée mais sans écran.
Compléments nécessaires aux maquettes (à signaler comme évolutions du MLD) :
- eleve : code_massar (unique, 1 lettre + 9 chiffres), sexe
- enseignement : coefficient de la matière pour la classe
- evaluation (libellé, semestre, date, coefficient, enseignement) ; note référence evaluation et inscription (unicité du couple)
- seance (jour, heure début/fin, salle, enseignement) pour les emplois du temps affichés
- appréciation par élève, matière et semestre ; décision du conseil

# Règles métier
- Note entre 0 et 20. Champ vide = non saisie (jamais 0).
- Moyenne d'une matière = moyenne des évaluations pondérée par le coefficient de l'évaluation.
- Moyenne générale = Σ(moyenne matière × coefficient matière) / Σ(coefficients des matières notées). Gérer « aucune note » et la division par zéro. Calcul en BigDecimal, arrondi HALF_UP à 2 décimales.
- Rang, moyenne de classe, min et max sont calculés, jamais écrits en dur.
- Statuts d'inscription : Validée, En attente, Incomplet. Affichage côté élève : Inscrit, En attente, Dossier incomplet, Transféré.
- Une seule inscription par élève et par année. Élève, classe et année obligatoires ; la classe doit correspondre au niveau.

# Sécurité
BCrypt, CSRF actif, autorisation par URL et par donnée (@PreAuthorize) : un parent ne voit que ses enfants, un élève que lui-même, un enseignant que ses classes et SES matières. Vérifier aussi côté serveur les identifiants envoyés par les formulaires. Aucun secret dans Git (.env ignoré, .env.example versionné).

# Données de démonstration (profil dev, génération reproductible)
- Comptes : Nadia Chraibi (admin, n.chraibi@ibnkhaldoun.ma), Karim Alaoui (enseignant de Mathématiques), Lina Benali (élève), Khalid Benali (parent de Lina et Adam). Mot de passe de démo défini dans .env.
- 1 248 élèves, 74 enseignants, 38 classes, 6 niveaux : 1AC 210, 2AC 225, 3AC 198, TC 205, 1BAC 214, 2BAC 196. 41 absences à la date de démo.
- Reprendre les noms, classes, codes Massar et statuts de la maquette 03.
- Bulletin de Lina (3AC-2, 32 élèves) : notes et coefficients de la maquette 10, rang 4e, 2 demi-journées d'absence dont 1 justifiée. Moyennes de classe et min–max : calculés (proches de la maquette).
- Date de démo configurable : lundi 14/12/2026. Année 2026-2027, semestre 1.

# Incohérences des maquettes : à corriger ainsi
1. La moyenne de Lina est 14,31 (443,5 / 31), pas 14,50. Afficher la valeur calculée partout.
2. Codes Massar : ceux de la maquette 03 font foi (la 07 en montre d'autres).
3. Écran 07 : Karim enseigne les Mathématiques, pas la Physique-Chimie. La liste de 3AC-2 ne contient que des élèves de 3AC-2.
4. « Coefficient 2 » sur l'écran 07 = coefficient de l'évaluation, différent du coefficient de la matière.
5. Adam Benali est en 1AC (le lycée n'a pas de niveau primaire 6AEP).

# Étapes (un commit minimum par étape, plusieurs si logique)
0. Analyse des maquettes + plan (sans code)
1. Initialisation Maven, MySQL, configuration, .gitignore, README
2. Gabarit commun + écran 01 (statique)
3. Comptes, rôles, authentification, redirection par rôle
4. Schéma complet Flyway, entités, repositories, données de démo
5. Liste des élèves : recherche, filtres, pagination par 10, export CSV
6. Ajout et modification d'un élève avec parent et validation (écran 04)
7. Inscriptions (écran 05)
8. Saisie des notes (écran 07), compteur et moyenne provisoire
9. Calculs + bulletin (écran 10), impression et PDF
10. Tableau de bord admin : indicateurs, graphique, alertes, dernières inscriptions
11. Tableau de bord enseignant : emploi du temps, progression de saisie
12. Tableaux de bord élève et parent
13. Revue de sécurité, pages 403/404, documentation (docs/), GitHub Actions

La recherche globale de la barre du haut fonctionne pour l'admin et est masquée pour les autres rôles. La cloche est décorative.

# Git
`git init` si nécessaire, `main` stable, une branche `feature/<module>` par étape fusionnée après vérification. Commits petits et atomiques au format feat:, fix:, docs:, chore:. Montre-moi les messages de commit à chaque étape. Ne fais aucun `git push` sans mon accord.

Commence par l'étape 0.
