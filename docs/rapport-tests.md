# Rapport de tests automatisés

Date d'exécution : **26/12/2026**  
Commande de référence : `mvn clean verify`
Résultat final : **170 tests exécutés, 170 réussis, 0 échoué, 0 erreur, 0 ignoré — BUILD SUCCESS**
Seuil JaCoCo : **55 % de lignes** (couverture réelle : **62,93 %**).

Les tests utilisent le profil Spring `test`. Aucun test ne se connecte à la base de
démonstration locale : les tests web et unitaires n'ont pas de base, et les tests de
données et d'intégration utilisent un conteneur **MySQL 8.4 Testcontainers** jetable
(`gestion_scolaire_test`). Les initialiseurs de démonstration (`@Profile("dev")`) ne sont
pas chargés et `app.demo.enabled=false` est actif.

## Outils et versions

| Outil | Version constatée |
|---|---|
| Java | 21.0.13 |
| Spring Boot | 4.2.1 |
| JUnit | Jupiter 6.1.3 (API JUnit 5 : `@Test`, `@ParameterizedTest`, extensions) |
| Mockito | 5.24.0 (`mockito-core`, `mockito-junit-jupiter`) |
| Spring Security Test | 7.2.1 |
| Testcontainers | 2.0.5 (`testcontainers-junit-jupiter`, `testcontainers-mysql`) |
| Image MySQL de test | `mysql:8.4` |
| Maven Surefire | 3.6.1 |
| JaCoCo | `jacoco-maven-plugin` 0.8.13 |
| Docker | Docker Desktop 29.10.1 |

## 1. Résultats par groupe

| # | Groupe | Quoi | Pourquoi | Comment | Outil | Tests | Réussis | Échoués | Ignorés |
|---|---|---|---|---|---:|---:|---:|---:|
| 1 | Unitaires | Règles métier, validation des notes, moyennes, inscriptions, élèves, CSV, BCrypt, calculs du tableau de bord | Vérifier rapidement les règles sans base ni serveur | Objets réels + repositories mockés, `MockitoExtension` | JUnit Jupiter 6.1.3, Mockito 5.24.0, AssertJ | 88 | 88 | 0 | 0 |
| 2 | Données | Contraintes SQL et requêtes des repositories, y compris les agrégats du tableau de bord | Vérifier le schéma Flyway et les requêtes JPQL sur un vrai MySQL | `@DataJpaTest`, `@AutoConfigureTestDatabase(NONE)`, conteneur MySQL Testcontainers | Spring Data JPA Test, Testcontainers 2.0.5, MySQL 8.4 | 24 | 24 | 0 | 0 |
| 3 | Web et sécurité | Accès anonyme, rôles, CSRF, contrôleurs, PDF, pages et rendu du tableau de bord admin | Vérifier le filtrage Spring Security et le comportement HTTP | `@WebMvcTest`, `MockMvc`, services mockés, `SecurityConfig` importée, `user()`/`csrf()` | Spring WebMVC Test, MockMvc, Spring Security Test 7.2.1 | 49 | 49 | 0 | 0 |
| 4 | Intégration | Ajout → inscription, saisie → bulletin/PDF, rollback, double clic, 403 parent/enseignant, connexion BCrypt, tableau de bord admin | Vérifier l'application complète et les transactions réelles | `@SpringBootTest`, `MockMvc`, services et repositories réels, MySQL Testcontainers | Spring Boot Test, MockMvc, Security Test, Testcontainers 2.0.5 | 9 | 9 | 0 | 0 |
| 5 | Couverture | Mesure JaCoCo et contrôle de seuil | Garantir un niveau minimal de couverture à chaque `verify` | Agent JaCoCo + rapport + règle `LINE COVEREDRATIO ≥ 0.55` au phase `verify` | `jacoco-maven-plugin` 0.8.13 | — (mesure les 170 tests ci-dessus) | — | — | — |
| | **Total des tests automatisés** | | | | | **170** | **170** | **0** | **0** |

### Détail du groupe 1 — Unitaires (88 tests)

| Classe de test | Tests | Objet |
|---|---:|---|
| `SaisieNotesServiceTest` | 29 | Validation `-0,5`, `0`, `20`, `20,5`, `15,555`, `abc`, `15,`, vide ; normalisation ; moyenne provisoire ; mise à jour/suppression ; requêtes forgées ; rôles ; évaluation par défaut ; verrou |
| `BulletinServiceTest` | 12 | Cas Lina `14,31`, pondération par évaluation et matière, note absente ignorée, matière sans note, classe sans note, coefficient nul, ex æquo, transféré exclu, accès élève/parent/enseignant, sélection admin |
| `EleveServiceTest` | 12 | Validation date, Code Massar, e-mail parent, classe/année/niveau, sexe, ajout et création du compte parent, changement de classe avec notes |
| `InscriptionServiceTest` | 11 | Création `VALIDEE`, `EN_ATTENTE`, `INCOMPLET` avec/sans parent, refus `VALIDEE`/`TRANSFERE`, changement de classe avec notes, paramètres obligatoires, page d'inscription |
| `DashboardAdminServiceTest` | 14 | Indicateurs, effectifs par niveau, hauteurs du graphique, alertes, 4 dernières inscriptions, comparaison `+36` avec `1212`, comparaison masquée/invalide, baisse/stable, singulier, aucune donnée sans division par zéro, absence d'année active |
| `CsvElevesServiceTest` | 4 | BOM UTF-8, en-tête, séparateurs, guillemets, sauts de ligne, neutralisation des formules |
| `ComptesDemoInitializerTest` | 3 | Création des 4 comptes avec mot de passe haché, non-duplication, mot de passe vide refusé |
| `UtilisateurDetailsServiceTest` | 2 | Chargement par e-mail (casse/espaces), compte inconnu |
| `SecurityConfigTest` | 1 | Hachage BCrypt avec sel aléatoire et vérification `matches` |

### Détail du groupe 2 — Données (24 tests)

`DonneesJpaTest` vérifie sur MySQL 8.4 containerisé :

- contraintes : e-mail utilisateur unique (insensible à la casse), compte actif avec
  e-mail/mot de passe obligatoires, rôle valide, Code Massar unique, inscription unique
  par élève/année, évaluation unique par enseignement/libellé/semestre, note unique par
  évaluation/inscription, note entre 0 et 20 (positive et négative), e-mail parent unique,
  expéditeur et destinataire de message différents ;
- requêtes : `trouverInscriptibles`, `rechercherEleves` (recherche, classe, statut,
  pagination), `rechercherTousEleves`, `rechercherRecentes`,
  `trouverPourSaisieNotes`, `trouverPourBulletin`, `trouverEnfantsPourBulletins`,
  `compterLiensAvecEleve`, `trouverNomsParEleveIds`, enseignements accessibles/par
  classe/matières d'un enseignant, évaluations par classe/semestre, notes par
  évaluation/inscription/classe/semestre, appréciations, décisions, absences et séances,
  méthodes simples des repositories de référence ;
- agrégats du tableau de bord : `compterClassesEtEffectifsParNiveau`,
  `trouverEvaluationsAvecNotesManquantes` (hors `TRANSFERE`, semestre et date de référence)
  et `compterInscriptionsSansParent`.

### Détail du groupe 3 — Web et sécurité (49 tests)

`WebEtSecuriteTest` vérifie avec `MockMvc` :

- 10 URL protégées anonymes redirigées vers `/login` ; `/` anonyme et `/login` accessible ;
- redirection de la racine vers l'espace du rôle pour `ADMIN`, `ENSEIGNANT`, `ELEVE`,
  `PARENT`, accès au bon espace et 403 sur les autres ;
- 14 combinaisons de rôles/URL interdites en 403 ;
- CSRF obligatoire sur `POST /admin/inscriptions`, `POST /enseignant/notes` et
  `POST /deconnexion` (403 sans jeton, redirection avec jeton) ;
- liste et export CSV admin, formulaire d'ajout valide/invalide, ajout d'élève ;
- inscription admin, message de succès et erreur métier ;
- saisie des notes enseignant/admin, transmission des seules clés `note_*`, valeur invalide
  conservée à l'écran ;
- bulletin élève, sélection admin, bulletin admin, téléchargement PDF avec en-tête
  `Content-Disposition` et `Cache-Control: no-store`, bullets parent, page d'impression
  autonome sans sidebar, 403 sur bulletin/PDF interdit ;
- tableau de bord admin : vue `admin/tableau-de-bord`, indicateurs, comparaison `+36`,
  graphique avec barre accentuée, alertes, dernières inscriptions, liens
  `/admin/eleves`, `/admin/inscriptions`, `Tout voir`, et états vides/comparaison masquée.

### Détail du groupe 4 — Intégration (9 tests)

`IntegrationTest` vérifie sur l'application complète et MySQL Testcontainers :

1. ajout d'un élève par `POST /admin/eleves` puis validation de son inscription par
   `POST /admin/inscriptions` ; contrôle du compte élève inactif, du parent créé, du lien
   parent-enfant, du statut et de la date ;
2. saisie des notes par `POST /admin/notes`, calcul du bulletin par l'API réelle et
   génération d'un vrai PDF (`%PDF`, en-têtes, taille > 1 000 octets) ;
3. rollback complet d'un ajout d'élève échouant en base (nom de parent trop long) : aucun
   utilisateur, élève, parent ou inscription résiduel ;
4. double clic simultané sur l'enregistrement des notes (2 threads) : 2 réponses métier
   réussies, exactement 2 notes en base, aucun doublon ;
5. double clic simultané sur une inscription (2 threads) : 1 succès, 1 refus métier,
   exactement 1 inscription `VALIDEE` ;
6. note invalide en base réelle : page 200, message d'erreur, aucune note modifiée ;
7. périmètre parent/enseignant : parent voit ses deux enfants et pas le troisième (page et
   PDF en 403 pour l'enfant non rattaché) ; enseignant obtient 403 sur une autre classe et
   200 sur sa classe, et 403 sur `/admin/bulletins` ;
8. connexion réelle par `POST /login` avec mots de passe BCrypt et redirection vers
   `/admin`, `/enseignant`, `/eleve`, `/parent` ; mauvais mot de passe redirigé vers
   `/login?error` ;
9. tableau de bord admin sur données réelles : 5 inscriptions, 2 niveaux, 1 absence,
   2 notes manquantes, 1 dossier sans parent, clôture au 23 janvier, 4 dernières
   inscriptions (la 5e est exclue) et liens.

## 2. Cas importants et résultats observés

| Cas | Résultat attendu | Résultat obtenu | Test |
|---|---|---|---|
| Note `-0,5` | Refusée, aucune écriture, saisies conservées | Refusée, message de format, 0 écriture | `SaisieNotesServiceTest` |
| Note `0` | Acceptée et enregistrée `0,00` | Acceptée, `0.00` enregistré, affichage `0` | `SaisieNotesServiceTest` |
| Note `20` | Acceptée et enregistrée `20,00` | Acceptée, `20.00` enregistré, affichage `20` | `SaisieNotesServiceTest` |
| Note `20,5` | Refusée avec message dédié | « La note ne peut pas dépasser 20. », aucune écriture | `SaisieNotesServiceTest` |
| Champ vide | Non saisi ; une note existante est supprimée | `delete` appelé, compteur 0, moyenne `null` | `SaisieNotesServiceTest` |
| Mélange valide + invalide | Aucune note enregistrée, valeurs brutes conservées | 0 `save`/`delete`, valeurs et erreur conservées | `SaisieNotesServiceTest`, `IntegrationTest` |
| Moyenne pondérée Lina (fixture unitaire : 5 inscriptions dont 1 `TRANSFERE`) | `14,31`, rang `4e / 4`, transféré exclu | `14,31`, `4e / 4`, effectif 4 | `BulletinServiceTest` |
| Note absente sur une évaluation | Ignorée, jamais comptée 0 | Matière Math `10` au lieu de 3,33 ; général `12,95` | `BulletinServiceTest` |
| Matière sans aucune note | `–`, mention « Moyenne provisoire », matière ignorée du général | Note/Moy. classe/Min–Max `–`, provisoire vrai, général `14,82` | `BulletinServiceTest` |
| Classe sans aucune note | `–` partout, aucun calcul en erreur | Moyenne `–`, rang `– / 4`, toutes lignes `–` | `BulletinServiceTest` |
| Coefficient d'évaluation nul | Aucune division par zéro, matière ignorée | Note `–`, provisoire, général `13,81` | `BulletinServiceTest` |
| Ex æquo | Même rang pour les deux élèves | Lina et élève 4 : `15,00`, tous deux `3e / 4` | `BulletinServiceTest` |
| Inscription `EN_ATTENTE` | Validée, classe et date mises à jour | `VALIDEE`, date `14/12/2026`, `creation=false` | `InscriptionServiceTest`, `IntegrationTest` |
| Inscription `INCOMPLET` sans parent | Refusée | Exception métier « aucun parent » | `InscriptionServiceTest` |
| Inscription `VALIDEE` ou `TRANSFERE` | Refusée | Exception métier, aucun `saveAndFlush` | `InscriptionServiceTest` |
| Changement de classe avec notes | Refusé | Exception champ `classeId` | `InscriptionServiceTest`, `EleveServiceTest` |
| Création du compte parent pour « Parent Integration » | `nom=Integration`, `prenom=Parent` | **Bug initial** : `nom=Parent`, `prenom=Integration` ; corrigé puis `nom=Integration`, `prenom=Parent` | `EleveServiceTest`, `IntegrationTest` |
| Contraintes uniques et `CHECK` MySQL | Rejet SQL | Rejets attendus (e-mail, Code Massar, inscription, évaluation, note, parent, rôle, message) | `DonneesJpaTest` |
| Accès anonyme aux URL métier | Redirection `/login` | 302 vers `/login` sur les 10 URL testées | `WebEtSecuriteTest` |
| Rôles croisés | 403 | 403 sur les 14 combinaisons testées | `WebEtSecuriteTest`, `IntegrationTest` |
| Formulaire sans CSRF | 403 | 403 sur inscription, notes et déconnexion ; succès avec jeton | `WebEtSecuriteTest` |
| Parent sur un autre enfant | 403 sur page et PDF | 403 sur page et PDF | `IntegrationTest` |
| Enseignant sur une autre classe | 403 | 403 sur `/enseignant/notes`, 200 sur sa classe | `IntegrationTest` |
| Rollback d'un ajout en échec | Aucune donnée partielle | 0 utilisateur/élève/parent/inscription ajouté | `IntegrationTest` |
| Double clic sur les notes (2 threads) | 2 réponses sans erreur, aucune ligne en double | 2 succès, 2 notes uniques (pas 4) | `IntegrationTest` |
| Double clic sur une inscription (2 threads) | 1 création, 1 refus propre | 1 succès, 1 refus métier, 1 inscription `VALIDEE` | `IntegrationTest` |
| Saisie → bulletin → PDF | Notes enregistrées, bulletin calculé, PDF téléchargeable | `15,50`, `1er / 2`, `12,8`, `10 – 15,5` ; PDF `%PDF` valide | `IntegrationTest` |
| Connexion réelle BCrypt | Redirection vers l'espace du rôle | `/admin`, `/enseignant`, `/eleve`, `/parent` ; erreur vers `/login?error` | `IntegrationTest` |
| Tableau de bord — configuration de démo `1212` | `1 248` élèves, `+36 par rapport à 2025-2026`, `74`, `38`, `41`, `3,3 % des élèves`, 6 niveaux | Tous les indicateurs calculés conformes, effectifs `210, 225, 198, 205, 214, 196`, hauteurs `93, 100, 88, 91, 95, 87 %` | `DashboardAdminServiceTest`, `WebEtSecuriteTest` |
| Tableau de bord — comparaison sans valeur ou invalide | Comparaison masquée | `comparaisonEleves=null`, `tendanceEleves=null`, bloc absent du HTML | `DashboardAdminServiceTest`, `WebEtSecuriteTest` |
| Tableau de bord — alertes de démo | `12 notes manquantes en Physique-Chimie, 2AC-1`, `3 dossiers sans parent associé`, clôture le `23 janvier` | 3 alertes avec types `attention`, `danger`, `neutre` et textes exacts | `DashboardAdminServiceTest`, `IntegrationTest` |
| Tableau de bord — alertes sans données | Aucune alerte, aucun message d'erreur | Liste vide, HTML « Aucune alerte à signaler. » | `DashboardAdminServiceTest`, `WebEtSecuriteTest` |
| Tableau de bord — 4 dernières inscriptions | 4 lignes triées par date desc, `INCOMPLET` affiché `Dossier incomplet` | Salma, Mehdi, Hajar, Anas ; 5e exclue en intégration | `DashboardAdminServiceTest`, `IntegrationTest` |
| Tableau de bord — base vide | `0` partout, aucune division par zéro | `0`, `0,0 % des élèves`, aucun niveau, aucune alerte, aucune inscription | `DashboardAdminServiceTest` |

## 3. Couverture JaCoCo par package

Rapport généré par `mvn clean verify` dans `target/site/jacoco/index.html` et
`target/site/jacoco/jacoco.csv` (88 classes analysées).

| Package | Lignes couvertes / totales | Lignes | Branches | Instructions | Méthodes |
|---|---:|---:|---:|---:|---:|
| `com.gestionscolaire` | 1 / 3 | 33,33 % | 0,00 % (0/0) | 37,50 % | 50,00 % |
| `com.gestionscolaire.config` | 49 / 604 | 8,11 % | 2,15 % (6/279) | 4,93 % | 23,08 % |
| `com.gestionscolaire.controller` | 193 / 218 | 88,53 % | 68,75 % (33/48) | 86,53 % | 89,74 % |
| `com.gestionscolaire.dto` | 387 / 430 | 90,00 % | 64,29 % (27/42) | 89,94 % | 86,21 % |
| `com.gestionscolaire.entity` | 220 / 395 | 55,70 % | 0,00 % (0/0) | 61,26 % | 48,50 % |
| `com.gestionscolaire.exception` | 6 / 6 | 100,00 % | 0,00 % (0/0) | 100,00 % | 100,00 % |
| `com.gestionscolaire.mapper` | 1 / 31 | 3,23 % | 0,00 % (0/12) | 3,26 % | 14,29 % |
| `com.gestionscolaire.service` | 837 / 1 005 | 83,28 % | 77,05 % (329/427) | 82,53 % | 80,42 % |
| **Total** | **1 694 / 2 692** | **62,93 %** | **48,89 % (395/808)** | **51,03 %** | **68,44 %** |

Le package `config` est bas principalement parce que `DonneesDemoInitializer` (542 lignes)
n'est jamais exécuté en profil `test` : les tests ne doivent pas toucher ni générer les
données de démonstration. Le contrôle `verify` exige `LINE COVEREDRATIO ≥ 0,55` pour le
bundle ; il est satisfait avec 62,93 %. Les nouvelles classes du tableau de bord sont
couvertes à 96,32 % pour `DashboardAdminService`, 100 % pour `TableauDeBordController` et
les trois nouveaux DTO.

## 4. Bugs trouvés et corrections

### Bug 1 — Prénom et nom inversés dans le compte parent créé

- **Révélé par** : `EleveServiceTest.ajouter_cree_un_compte_eleve_inactif_le_parent_et_une_inscription_en_attente`,
  puis confirmé en intégration par
  `IntegrationTest.ajouter_un_eleve_puis_l_inscrire_avec_les_ecrans_admin`.
- **Symptôme** : pour un parent saisi « Parent Test », le compte `utilisateur` créé
  recevait `nom = "Parent"` et `prenom = "Test"` au lieu de `nom = "Test"` et
  `prenom = "Parent"`. L'identité du parent créé était donc inversée.
- **Cause** : `EleveService.decouperNomComplet` construisait `NomParent` avec le morceau
  après l'espace en premier et celui avant l'espace en second, alors que
  `new Utilisateur(..., nomParent.nom(), nomParent.prenom(), ...)` attend le nom puis le
  prénom.
- **Correction** (commit séparé `f25e82a`, `fix: corriger l'ordre prenom nom du compte parent cree`) :
  `new NomParent(texte.substring(0, espace), texte.substring(espace + 1))` — une ligne
  dans `src/main/java/com/gestionscolaire/service/EleveService.java`.
- **Vérification** : le test unitaire et le test d'intégration passent sans modification
  de leurs assertions `nom`/`prenom` ; les 170 tests sont verts.

Aucun nouveau bug applicatif n'a été révélé par les tests du tableau de bord
administrateur.

### Ajustements de tests (pas des bugs applicatifs)

Plusieurs attentes de tests mal écrites ont été corrigées pendant la construction de la
suite, sans modifier le code applicatif et sans assouplir d'assertion métier :

- `@CsvSource` séparait les valeurs décimales contenant une virgule (séparateur changé en
  `;` et affichage normalisé vérifié séparément) ;
- libellé CSV attendu `Dossier incomplet` (et non `Incomplet`) ;
- `BigDecimal` `16` et `16,00` comparés par valeur (`isEqualByComparingTo`) ;
- exceptions SQL `CHECK` via `JdbcTemplate` attendues en `DataAccessException`
  (`UncategorizedSQLException`) et non `DataIntegrityViolationException` ;
- profil `test` activé explicitement sur `@WebMvcTest` pour `modeDemo=false` ;
- redirection anonyme attendue exactement vers `/login` ;
- lectures paresseuses dans un test d'intégration rechargées par identifiant ;
- message d'inscription attendu « validée » lorsqu'une inscription `EN_ATTENTE` existait
  déjà (et non « créée et validée ») ;
- apostrophe HTML échappée (`&#39;`) et identifiant de l'année de test pour le tableau de
  bord ;
- attente de comparaison du tableau de bord corrigée quand l'année de test n'a pas
  d'identifiant (le total devenait 0).

Aucun test n'a été changé pour faire passer le bug de nommage du parent : c'est le
service qui a été corrigé dans le commit `fix:` séparé.

## 5. Ce qui n'est pas testé

- `DonneesDemoInitializer` (générateur des 1 248 élèves et 22 395 notes) : volontairement
  non exécuté en profil `test` pour ne jamais toucher à la base de démo.
- Le mapping MapStruct généré `EleveMapperImpl` (couverture 3,23 %) n'est pas testé
  directement ; les écrans de liste utilisent des DTO mockés ou des requêtes de données.
- Le JavaScript navigateur : compteur/moyenne en direct, confirmations de changement de
  sélection et de vidage, blocage du double envoi, lancement de l'impression.
- Le rendu visuel et responsive (comparaison pixel, 1600×1000/1086, petits écrans,
  navigateurs autres que Chrome), y compris le rendu du graphique du tableau de bord.
- Le rendu graphique du PDF et le nombre de pages contrôlé automatiquement : les tests
  d'intégration vérifient l'en-tête, le type MIME et la signature `%PDF` ; la mise en page
  A4, les polices embarquées et les accents ont été contrôlés manuellement.
- Le parcours complet de modification d'un élève et de la liste paginée/filtres de
  l'écran élèves (seule la règle de changement de classe avec notes et l'export CSV sont
  couverts).
- Les branches `DataIntegrityViolationException`/`ConcurrencyFailureException` du
  contrôleur d'inscription, les messages, la réinitialisation de mot de passe, la
  limitation de tentatives, les en-têtes de sécurité avancés et les tests de charge.
- Les écrans non encore développés (tableaux de bord définitifs enseignant, élève, parent,
  messagerie) et les entités `Message`/`Seance` au-delà des requêtes et contraintes
  testées.
- La valeur `app.demo.effectif-2025-2026=1212` est une valeur de démonstration : la base
  ne contient qu'une seule année scolaire. Le cas « sans valeur » est testé, mais aucune
  donnée réelle 2025-2026 n'existe en base.

## 6. Vérifications manuelles des étapes précédentes (hors tests automatisés)

Ces vérifications ont été faites à la main lors des étapes 8, 9 et 10 ; elles ne sont
**pas** comptées dans les 170 tests automatisés.

- **Étape 8 — saisie des notes (écran 07)** :
  - requêtes HTTP réelles avec comptes admin/enseignant/élève/parent/anonyme ; 403 sur
    classe, matière, évaluation, inscription forgées ;
  - tests navigateur Chrome : compteur et moyenne en direct, confirmation avant changement
    de sélection et avant suppression, refus de ces confirmations sans écriture ;
  - test de deux POST simultanés : 2 réponses 302, une seule note en base, aucun 500 ;
  - valeurs invalides (`20,5`, `-0,5`, `15,555`, `abc`, `15,`) : aucune écriture ;
  - restauration des données : 22 395 notes, 3AC-2 24/32, 2AC-3 13/33, TC-3 0/29.
- **Étape 9 — bulletins (écran 10)** :
  - comparaison visuelle en 1600×1086 avec la maquette 10 (positions de carte, logo,
    bandeau, tableau, synthèse, signatures) ;
  - comptes réels : Lina `14,31`, `4e / 32`, `2 demi-journées` ; Adam `13,20`,
    `12e / 35` ; Khalid voit ses deux enfants ;
  - PDF réellement généré, ouvert et converti en image : 1 page A4, accents corrects,
    polices Inter TTF embarquées ;
  - page « Imprimer » autonome sans sidebar ni topbar, impression navigateur sur 1 page A4 ;
  - 403 sur identifiant ou rôle modifié (page, PDF, impression) ; `ENSEIGNANT` 403 sur
    toutes les URL de bulletins ;
  - comptage SQL réel : 9 requêtes pour un bulletin admin, 10 pour un élève ou un parent
    (contrôle d'appartenance), 3 pour une sélection admin ou parent ;
  - cas limites manuels : matière sans note (`–` + provisoire), classe sans note, ex æquo,
    note absente ignorée ; restauration finale des données de démo.
- **Étape 10 — tableau de bord administrateur (écran 02)** :
  - comparaison visuelle 1600×1000 avec la maquette 02 : cartes KPI, graphique, alertes,
    tableau des 4 dernières inscriptions, boutons et liens ;
  - valeurs réelles de la base : `1 248` élèves, `74` enseignants, `38` classes, `41`
    absences le 14/12/2026 (`3,3 % des élèves`), effectifs `210 / 225 / 198 / 205 / 214 /
    196`, alerte `12 notes manquantes en Physique-Chimie, 2AC-1`, `3 dossiers sans parent
    associé`, clôture le `23 janvier` ;
  - comparaison `+36 par rapport à 2025-2026` obtenue avec la valeur de démo `1212`
    (`app.demo.effectif-2025-2026` dans `application-dev.yml`) ; valeur absente testée
    pour masquer la comparaison ;
  - les 4 dernières inscriptions sont Salma El Amrani, Mehdi Bennani, Hajar Chraibi et
    Anas Lahlou, avec les dates et statuts de la maquette (`Dossier incomplet` pour Anas) ;
  - liens vérifiés : `Voir les élèves` → `/admin/eleves`, `+ Nouvelle inscription` →
    `/admin/inscriptions`, `Tout voir` → `/admin/inscriptions` ;
  - comptage SQL réel sur `GET /admin` avec journal Hibernate : **7 requêtes** constantes
    (année active, enseignants, classes/effectifs par niveau, absences, évaluation avec
    notes manquantes, inscriptions sans parent, 4 dernières inscriptions), aucune requête
    par niveau ou par ligne ;
  - application arrêtée après comparaison, base de démo intacte.
- Les tests automatisés ci-dessus reprennent plusieurs de ces règles, mais les contrôles
  visuels, PDF/image et navigateur restent des vérifications manuelles séparées.

## 7. Commits de la branche `feature/tests`

```text
6bfa0c4 test: couverture jacoco et verification mvn verify
bf6808e test: tests d'integration parcours, rollback et double clic
989c170 test: tests web et securite MockMvc spring-security-test
a6c0683 test: tests de donnees DataJpa et Testcontainers MySQL
f25e82a fix: corriger l'ordre prenom nom du compte parent cree
d041ffb test: tests unitaires regles metier, notes, moyennes et inscriptions
```

Le rapport lui-même est ajouté par un commit `docs:` distinct. Aucun `git push` n'a été
effectué. Les tests du tableau de bord administrateur ont été ajoutés à l'étape 10 sur la
branche `feature/dashboard-admin`.
