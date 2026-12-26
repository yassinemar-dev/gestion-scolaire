# Rapport de tests automatisés

Date d'exécution : **26/12/2026**  
Commande de référence : `mvn clean verify`
Résultat final : **220 tests exécutés, 220 réussis, 0 échoué, 0 erreur, 0 ignoré — BUILD SUCCESS**
Seuil JaCoCo : **55 % de lignes** (couverture réelle : **69,29 %**).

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
| 1 | Unitaires | Règles métier, validation des notes, moyennes, inscriptions, élèves, CSV, BCrypt, profils, calculs des tableaux de bord admin, enseignant, élève et parent | Vérifier rapidement les règles sans base ni serveur | Objets réels + repositories mockés, `MockitoExtension` | JUnit Jupiter 6.1.3, Mockito 5.24.0, AssertJ | 115 | 115 | 0 | 0 |
| 2 | Données | Contraintes SQL et requêtes des repositories, y compris les agrégats et les données des tableaux de bord | Vérifier le schéma Flyway et les requêtes JPQL sur un vrai MySQL | `@DataJpaTest`, `@AutoConfigureTestDatabase(NONE)`, conteneur MySQL Testcontainers | Spring Data JPA Test, Testcontainers 2.0.5, MySQL 8.4 | 33 | 33 | 0 | 0 |
| 3 | Web et sécurité | Accès anonyme, rôles, CSRF, en-têtes de sécurité, pages d'erreur, contrôleurs, PDF, pages et rendu des tableaux de bord admin, enseignant, élève et parent | Vérifier le filtrage Spring Security et le comportement HTTP | `@WebMvcTest`, `MockMvc`, services mockés, `SecurityConfig` importée, `user()`/`csrf()` | Spring WebMVC Test, MockMvc, Spring Security Test 7.2.1 | 60 | 60 | 0 | 0 |
| 4 | Intégration | Ajout → inscription, saisie → bulletin/PDF, rollback, double clic, 403 parent/enseignant, connexion BCrypt, tableaux de bord admin, enseignant, élève et parent | Vérifier l'application complète et les transactions réelles | `@SpringBootTest`, `MockMvc`, services et repositories réels, MySQL Testcontainers | Spring Boot Test, MockMvc, Security Test, Testcontainers 2.0.5 | 12 | 12 | 0 | 0 |
| 5 | Couverture | Mesure JaCoCo et contrôle de seuil | Garantir un niveau minimal de couverture à chaque `verify` | Agent JaCoCo + rapport + règle `LINE COVEREDRATIO ≥ 0.55` au phase `verify` | `jacoco-maven-plugin` 0.8.13 | — (mesure les 220 tests ci-dessus) | — | — | — |
| | **Total des tests automatisés** | | | | | **220** | **220** | **0** | **0** |

### Détail du groupe 1 — Unitaires (115 tests)

| Classe de test | Tests | Objet |
|---|---:|---|
| `DashboardEleveServiceTest` | 8 | Données de Lina (`14,31`, `4e / 32`, `▲ 2 places` avec le rang précédent `6`), absences `2` dont `1 justifiée`, prochain devoir `Physique-Chimie` le `mardi 15 décembre`, 4 dernières notes et 4 cours du jour, rang précédent absent/invalide masqué, baisse/stable/une place, états vides, dimanche sans séance, rôles refusés, profil introuvable et année inactive |
| `DashboardParentServiceTest` | 5 | Enfants triés par identifiant (Lina puis Adam), moyennes/rangs issus des bulletins, `Rang 4e sur 32`, `Rang 12e sur 35`, absences par enfant, initiales/couleurs, 3 dernières notes de Lina et lien `/parent/bulletins/1`, parent sans enfant, rôles refusés, libellés au pluriel et rang absent masqué |
| `ProfilConnecteServiceTest` | 4 | Libellé `Élève · 3AC-2` via l'inscription active, repli `Élève` sans inscription, libellés/couleurs parent et admin, abréviation `Enseignant · Maths` et repli `Enseignant` |
| `DashboardEnseignantServiceTest` | 10 | KPI de Karim (4 classes, 128 élèves, 3 évaluations à saisir, moyenne 12,3), appariement des mêmes élèves pour la tendance (+1,0), propriétés 24/34/13/0 notes, ordre de la maquette 06 et repli alphabétique, styles et largeurs des barres, lien `Saisir` vers 3AC-2 / évaluation 254, 3 séances du lundi, états vides, bascule stable, baisse, libellés multiples, dimanche sans séance, rôles refusés et profil enseignant absent |
| `SaisieNotesServiceTest` | 29 | Validation `-0,5`, `0`, `20`, `20,5`, `15,555`, `abc`, `15,`, vide ; normalisation ; moyenne provisoire ; mise à jour/suppression ; requêtes forgées ; rôles ; évaluation par défaut ; verrou |
| `BulletinServiceTest` | 12 | Cas Lina `14,31`, pondération par évaluation et matière, note absente ignorée, matière sans note, classe sans note, coefficient nul, ex æquo, transféré exclu, accès élève/parent/enseignant, sélection admin |
| `EleveServiceTest` | 12 | Validation date, Code Massar, e-mail parent, classe/année/niveau, sexe, ajout et création du compte parent, changement de classe avec notes |
| `InscriptionServiceTest` | 11 | Création `VALIDEE`, `EN_ATTENTE`, `INCOMPLET` avec/sans parent, refus `VALIDEE`/`TRANSFERE`, changement de classe avec notes, paramètres obligatoires, page d'inscription |
| `DashboardAdminServiceTest` | 14 | Indicateurs, effectifs par niveau, hauteurs du graphique, alertes, 4 dernières inscriptions, comparaison `+36` avec `1212`, comparaison masquée/invalide, baisse/stable, singulier, aucune donnée sans division par zéro, absence d'année active |
| `CsvElevesServiceTest` | 4 | BOM UTF-8, en-tête, séparateurs, guillemets, sauts de ligne, neutralisation des formules |
| `ComptesDemoInitializerTest` | 3 | Création des 4 comptes avec mot de passe haché, non-duplication, mot de passe vide refusé |
| `UtilisateurDetailsServiceTest` | 2 | Chargement par e-mail (casse/espaces), compte inconnu |
| `SecurityConfigTest` | 1 | Hachage BCrypt avec sel aléatoire et vérification `matches` |

### Détail du groupe 2 — Données (33 tests)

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
- agrégats des tableaux de bord : `compterClassesEtEffectifsParNiveau`,
  `trouverEvaluationsAvecNotesManquantes` (hors `TRANSFERE`, semestre et date de référence),
  `compterInscriptionsSansParent`, `compterEffectifsParClasseEnseignant`,
  `trouverPourEnseignantEtSemestre`, `trouverNotesParEvaluationEtInscriptionEnseignant`
  (notes détaillées pour apparier les élèves) et `trouverPourEnseignantEtJour`
  (enseignant et année filtrés, `TRANSFERE` exclu des effectifs et des notes) ;
- données élève/parent : `trouverActiveParUtilisateurId` (classe active),
  `compterParEleve` (absences et absences justifiées par période),
  `trouverProchainsPourEleve` (évaluation future de la classe, semestre et année),
  `trouverDernieresNotesEleve` (tri par date décroissante, limite, `TRANSFERE` et
  autre semestre exclus) et `trouverPourEleveEtJour` (séances du jour de la classe).

### Détail du groupe 3 — Web et sécurité (60 tests)

`WebEtSecuriteTest` vérifie avec `MockMvc` :

- 10 URL protégées anonymes redirigées vers `/login` ; `/` anonyme et `/login` accessible ;
- redirection de la racine vers l'espace du rôle pour `ADMIN`, `ENSEIGNANT`, `ELEVE`,
  `PARENT`, accès au bon espace et 403 sur les autres ;
- 14 combinaisons de rôles/URL interdites en 403 ;
- en-têtes de sécurité HTTP sur `/login` et `/admin` : `Content-Security-Policy`
  (`default-src 'self'`, `script-src 'self'`, `frame-ancestors 'none'`),
  `Referrer-Policy: no-referrer`, `Permissions-Policy`,
  `X-Content-Type-Options: nosniff`, `X-Frame-Options: DENY` et
  `Cache-Control: no-store` ;
- pages d'erreur 403, 404 et 500 sur `/error` : statut HTTP, vue `error/403`,
  `error/404` ou `error/500`, titre français, absence de message d'exception,
  d'URL interne, de `timestamp` et de page Whitelabel ; accès direct à `/error`
  en 500 propre ;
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
  `/admin/eleves`, `/admin/inscriptions`, `Tout voir`, et états vides/comparaison masquée ;
- tableau de bord enseignant : vue `enseignant/tableau-de-bord` pour `ENSEIGNANT`
  (403 pour les autres rôles), salutation, 4 KPI, `Devoir n°2 en cours`, moyenne `12,3`
  et `Stable vs devoir n°1`, 3 séances, progression `24/32` en `width:75%` et `34/34`,
  lien `Saisir` vers `/enseignant/notes?classe=15&matiere=1&evaluation=254`, et états
  vides sans séance ni évaluation ;
- tableau de bord élève : vue `eleve/tableau-de-bord` pour `ELEVE` (403 pour les autres
  rôles), topbar `Élève · 3AC-2`, `14,31`, `4e / 32`, `▲ 2 places`, absences, prochain
  devoir, 4 dernières notes, 4 cours du jour, lien `/eleve/bulletins`, et états vides
  sans évolution ni note ;
- tableau de bord parent : vue `parent/tableau-de-bord` pour `PARENT` (403 pour les
  autres rôles), `Bonjour M. …`, cartes Lina et Adam (`14,31 / 20`, `13,20 / 20`,
  `Rang 4e sur 32`, absences), `Dernières notes de Lina`, lien
  `/parent/bulletins/1`, et message vide sans enfant.

### Détail du groupe 4 — Intégration (12 tests)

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
   inscriptions (la 5e est exclue) et liens ;
10. tableau de bord enseignant sur données réelles : seules ses classes et ses séances
    apparaissent (aucune donnée de l'autre enseignant sur `1AC-1`), 1 classe, 2 élèves,
    1 évaluation incomplète, moyenne `14,0` et `4,0 vs devoir n°1` (la tendance
    n'apparie que Lina, seule élève notée aux deux devoirs ; la note du devoir n°1
    d'Omar est ignorée), progression `1/2` à `50 %`, lien `Saisir` portant les
    identifiants réels de l'enseignement ;
11. tableau de bord élève sur données réelles : vue `eleve/tableau-de-bord`, topbar
    `Élève · 3AC-2`, moyenne et rang strictement égaux à ceux de `BulletinService`,
    absences `2` dont `1 justifiée`, prochain devoir `Physique-Chimie` le
    `mardi 15 décembre`, 2 dernières notes et 2 séances du jour, aucune donnée d'Omar,
    évolution masquée en l'absence de configuration de rang précédent ;
12. tableau de bord parent sur données réelles : seuls Lina et Adam apparaissent (Omar
    est exclu), cartes triées, moyennes et rangs égaux à `BulletinService`, absences
    non justifiées, 2 dernières notes de Lina, lien vers `/parent/bulletins/{id}` qui
    ouvre le bulletin de Lina et renvoie 403 pour le bulletin d'Omar.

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
| Tableau de bord enseignant — Karim, démo | 4 classes, 128 élèves, 3 évaluations à saisir, moyenne `12,3` et tendance `Stable`, 3 séances le lundi | 4 classes `3AC-2, 2AC-1, 2AC-3, TC-3`, 128 élèves, 3 évaluations `Devoir n°2 en cours`, `12,3`, `Stable vs devoir n°1`, 3 séances | `DashboardEnseignantServiceTest` |
| Tableau de bord enseignant — tendance appariée | Comparer les mêmes élèves notés aux deux devoirs ; moyenne affichée = devoir n°2 | 71 élèves appariés : `+1,0` (haussier) malgré 28 notes non appariées à `20` au devoir n°1 ; intégration : Lina `14 vs 10` = `+4,0`, Omar ignoré | `DashboardEnseignantServiceTest`, `IntegrationTest` |
| Tableau de bord enseignant — progression par classe | Ordre maquette 06 : `24/32` teal, `34/34` vert, `13/33` orange, `0/29` piste vide | `75 %`, `100 %`, `39 %`, `0 %` avec styles `encours`, `termine`, `faible`, `vide` | `DashboardEnseignantServiceTest`, `IntegrationTest` |
| Tableau de bord enseignant — lien Saisir | Dernière évaluation incomplète la plus avancée | `/enseignant/notes?classe=15&matiere=1&evaluation=254` (3AC-2, Devoir n°2) | `DashboardEnseignantServiceTest`, `WebEtSecuriteTest`, vérification navigateur |
| Tableau de bord enseignant — périmètre | Aucune classe, séance ou note d'un autre enseignant | 0 donnée de `1AC-1` / autre enseignant ; 1 classe et 2 séances pour Karim en intégration | `IntegrationTest` |
| Tableau de bord enseignant — états limites | Sans classe, sans note, tout saisi, moyenne en baisse, dimanche | `–`, 0 %, 8 évaluations à saisir, `Toutes les notes sont saisies`, `10,0` / `2,0`, `0 séance` sans requête | `DashboardEnseignantServiceTest` |
| Tableau de bord élève — Lina, démo | `14,31`, `4e / 32`, `▲ 2 places`, `2` absences dont `1 justifiée`, prochain devoir le `mardi 15 décembre`, 4 notes, 4 cours | Toutes les valeurs et listes conformes, badge `succes`/`attention`/`danger`, pastilles et séances exactes | `DashboardEleveServiceTest`, `IntegrationTest`, vérification navigateur |
| Tableau de bord élève — évolution du rang | `▲ 2 places` avec précédent `6`, indications masquées sans précédent ou invalide | `6 → 4` : `▲ 2 places` ; `2 → 4` : `▼ 2 places` ; `4 → 4` : `Stable` ; `5 → 4` : `▲ 1 place` ; `""`, `abc`, `0`, `-3` : `null` | `DashboardEleveServiceTest` |
| Tableau de bord élève — états limites | Sans note, sans devoir, sans cours, dimanche, absence unique, aucune absence | `–` / `Aucun devoir à venir`, listes vides, `0 séance`, `1 demi-journée`, `Aucune absence` | `DashboardEleveServiceTest`, `WebEtSecuriteTest` |
| Tableau de bord parent — enfants | Seuls les enfants rattachés, triés par identifiant, moyennes/rangs identiques aux bulletins | Lina puis Adam ; `14,31` / `4e sur 32`, `13,20` / `12e sur 35`, absence non justifiée de chacun, 3 notes de Lina, lien `/parent/bulletins/1` | `DashboardParentServiceTest`, `IntegrationTest`, vérification navigateur |
| Tableau de bord parent — sans enfant | Tableau vide, aucune requête de notes ni d'absences | `Aucun enfant rattaché à votre compte.`, listes vides, `urlBulletin=null` | `DashboardParentServiceTest`, `WebEtSecuriteTest` |
| Tableau de bord parent — accès | Un parent ne voit pas l'enfant d'un autre | Omar absent de la page ; `/parent/bulletins/{omar}` en 403 | `IntegrationTest` |
| Topbar élève | `Élève · 3AC-2` déduit de l'inscription active | `Élève · 3AC-2`, initiales `LB`, repli `Élève` sans inscription | `ProfilConnecteServiceTest`, `IntegrationTest` |
| En-têtes de sécurité HTTP | CSP, Referrer, Permissions, X-Frame, nosniff et Cache-Control présents sur pages publiques et authentifiées | `default-src 'self'`, `frame-ancestors 'none'`, `no-referrer`, `camera=(), microphone=(), geolocation=()`, `DENY`, `nosniff`, `no-store` | `WebEtSecuriteTest`, vérification HTTP réelle |
| Pages d'erreur 403, 404, 500 | Pages françaises propres, sans trace, message technique, timestamp ni URL interne | Vues `error/403`, `error/404`, `error/500`, statuts 403/404/500 conservés, aucun détail technique dans le HTML | `WebEtSecuriteTest`, vérification HTTP réelle |
| Cookie de session | `HttpOnly`, `SameSite=Lax`, `Secure` configurable | `JSESSIONID=…; Path=/; HttpOnly; SameSite=Lax` (`Secure` via `SESSION_COOKIE_SECURE=true`) | Vérification HTTP réelle (hors test automatisé) |

## 3. Couverture JaCoCo par package

Rapport généré par `mvn clean verify` dans `target/site/jacoco/index.html` et
`target/site/jacoco/jacoco.csv` (103 classes analysées).

| Package | Lignes couvertes / totales | Lignes | Branches | Instructions | Méthodes |
|---|---:|---:|---:|---:|---:|
| `com.gestionscolaire` | 1 / 3 | 33,33 % | 0,00 % (0/0) | 37,50 % | 50,00 % |
| `com.gestionscolaire.config` | 53 / 608 | 8,72 % | 2,15 % (6/279) | 5,38 % | 28,57 % |
| `com.gestionscolaire.controller` | 223 / 248 | 89,92 % | 72,22 % (39/54) | 88,14 % | 90,00 % |
| `com.gestionscolaire.dto` | 548 / 595 | 92,10 % | 69,23 % (36/52) | 91,95 % | 88,57 % |
| `com.gestionscolaire.entity` | 227 / 395 | 57,47 % | 0,00 % (0/0) | 63,14 % | 51,50 % |
| `com.gestionscolaire.exception` | 6 / 6 | 100,00 % | 0,00 % (0/0) | 100,00 % | 100,00 % |
| `com.gestionscolaire.mapper` | 1 / 31 | 3,23 % | 0,00 % (0/12) | 3,26 % | 14,29 % |
| `com.gestionscolaire.service` | 1 260 / 1 461 | 86,24 % | 74,52 % (503/675) | 85,89 % | 84,57 % |
| **Total** | **2 319 / 3 347** | **69,29 %** | **54,48 % (584/1 072)** | **58,32 %** | **73,74 %** |

Le package `config` est bas principalement parce que `DonneesDemoInitializer` (542 lignes)
n'est jamais exécuté en profil `test` : les tests ne doivent pas toucher ni générer les
données de démonstration. Le contrôle `verify` exige `LINE COVEREDRATIO ≥ 0,55` pour le
bundle ; il est satisfait avec 69,29 %. Les classes du tableau de bord administrateur
restent couvertes à 96,32 % pour `DashboardAdminService` et 100 % pour
`TableauDeBordController` (42/42). Pour l'étape 11, `DashboardEnseignantService` est
couvert à 93,77 % (241/257 lignes) et les DTO enseignant à 95,24 %
(`ProgressionClasseDto`), 100 % (`TableauBordEnseignantDto`) et 90 % (`SeanceJourDto`).
Pour l'étape 12 : `DashboardEleveService` 92,93 % (92/99), `DashboardParentService`
87,50 % (49/56), `DashboardNotes` 92,59 % (25/27), `DashboardAbsences` 83,33 % (10/12)
et `ProfilConnecteService` 97,06 % (33/34). Pour l'étape 13 : `ErreurController` 100 %
(10/10) et `SecurityConfig` 94,29 % (33/35).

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
  de leurs assertions `nom`/`prenom` ; les 170 tests de l'étape étaient verts.

Aucun nouveau bug applicatif n'a été révélé par les tests des tableaux de bord
administrateur, enseignant, élève et parent.

### Failles et durcissements de l'étape 13 — revue de sécurité

Trois problèmes ont été trouvés lors de la revue de sécurité et corrigés dans des
commits `fix:` séparés sur la branche `feature/securite-documentation` :

1. **Cookie de session sans `SameSite`** (commit `31593ff`, `fix: durcir le cookie de
   session`) : seul `HttpOnly` était présent. Correction : `http-only: true`,
   `same-site: lax`, `secure: ${SESSION_COOKIE_SECURE:false}`, timeout de session
   `30m` dans `application.yml` ; `SESSION_COOKIE_SECURE=true` documenté pour HTTPS.
2. **En-têtes de sécurité HTTP incomplets** (commit `2c0ccda`, `fix: ajouter les
   en-tetes de securite HTTP`) : seuls `X-Frame-Options`, `X-Content-Type-Options` et
   `Cache-Control` étaient envoyés. Correction dans `SecurityConfig` : ajout de
   `Content-Security-Policy` (scripts/ressources locaux, `frame-ancestors 'none'`),
   `Referrer-Policy: no-referrer` et `Permissions-Policy` ; test dédié dans
   `WebEtSecuriteTest`.
3. **Pages d'erreur par défaut exposant un JSON technique** (commit `c4aac84`, `fix:
   pages d'erreur 403 404 500 sans details techniques`) : une requête inconnue
   renvoyait `{"timestamp":…,"status":404,"error":"Not Found","path":…}`. Correction :
   `ErreurController` et vues `error/403`, `error/404`, `error/500` avec fragments
   communs, statut conservé et aucun détail technique ; tests 403/404/500 et accès
   direct `/error` dans `WebEtSecuriteTest`.

Vérifications associées : aucun secret ni fichier `.env` dans l'historique Git
(scanné sur tous les objets du dépôt et toutes les branches) ; autorisation par URL
et par donnée, CSRF et mots de passe BCrypt confirmés conformes ; en-têtes et cookie
contrôlés sur l'application réelle.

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
  navigateurs autres que Chrome), y compris le rendu du graphique et des tableaux de
  bord administrateur, enseignant, élève et parent.
- Le rendu graphique du PDF et le nombre de pages contrôlé automatiquement : les tests
  d'intégration vérifient l'en-tête, le type MIME et la signature `%PDF` ; la mise en page
  A4, les polices embarquées et les accents ont été contrôlés manuellement.
- Le parcours complet de modification d'un élève et de la liste paginée/filtres de
  l'écran élèves (seule la règle de changement de classe avec notes et l'export CSV sont
  couverts).
- Les branches `DataIntegrityViolationException`/`ConcurrencyFailureException` du
  contrôleur d'inscription, les messages, la réinitialisation de mot de passe, la
  limitation de tentatives, les en-têtes de sécurité avancés et les tests de charge.
- Les écrans non encore développés (messagerie) et les entités `Message`/`Seance`
  au-delà des requêtes et contraintes testées.
- La valeur `app.demo.effectif-2025-2026=1212` et la valeur `app.demo.rang-precedent=6`
  sont des valeurs de démonstration : la base ne contient qu'une seule année scolaire et
  aucun classement précédent. Les cas « sans valeur » ou invalide sont testés, mais aucune
  donnée réelle 2025-2026 ou de rang antérieur n'existe en base.
- Le workflow GitHub Actions `.github/workflows/ci.yml` n'a pas encore été exécuté, car
  aucun `git push` n'a été effectué.
- Le drapeau `Secure` du cookie de session derrière HTTPS n'est pas vérifié en local
  (le `.env` de démonstration utilise `SESSION_COOKIE_SECURE=false` en HTTP) : il est
  documenté et configurable par variable d'environnement.

## 6. Vérifications manuelles des étapes précédentes (hors tests automatisés)

Ces vérifications ont été faites à la main lors des étapes 8, 9, 10, 11, 12 et 13 ;
elles ne sont **pas** comptées dans les 220 tests automatisés.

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
- **Étape 11 — tableau de bord enseignant (écran 06)** :
  - comparaison visuelle en 1600×1000 avec la maquette 06 : 4 cartes KPI de `299 × 127 px`,
    grille `1.5fr / 1fr` (gauche `739 px`, droite `493 px`), en-têtes de carte de `56 px`,
    3 lignes de séances et 4 lignes de progression, aucune erreur console ;
  - valeurs réelles pour Karim Alaoui : `4` classes (`3AC-2, 2AC-1, 2AC-3, TC-3`),
    `128` élèves suivis, `3` évaluations à saisir avec `Devoir n°2 en cours`, moyenne
    générale `12,3` et tendance `Stable vs devoir n°1` (mêmes 71 élèves notés aux deux
    devoirs, moyenne `12,33` aux deux) ;
  - séances du lundi 14/12/2026 : `08:30–09:30` 3AC-2 Salle 12, `10:30–12:30` 2AC-1
    Salle 07, `14:30–15:30` TC-3 Salle 21 ;
  - progression de la dernière évaluation par classe, dans l'ordre de la maquette 06 :
    3AC-2 `24/32` (`75 %` teal), 2AC-1 `34/34` (`100 %` vert), 2AC-3 `13/33`
    (`39 %` orange), TC-3 `0/29` (`0 %`, piste vide) ;
  - écarts assumés par rapport à la maquette : `3` évaluations à saisir au lieu de `2`
    (exigence explicite), moyenne `12,3` calculée depuis les notes réelles au lieu de
    `12,9`, et recherche globale absente de la topbar enseignant selon la règle
    existante ;
  - lien `Saisir` suivi dans Chrome : ouvre
    `/enseignant/notes?classe=15&matiere=1&evaluation=254` avec 3AC-2 / `Devoir n°2 – S1`,
    32 lignes et `24 notes saisies sur 32`, sans erreur console ;
  - comptage SQL réel sur `GET /enseignant` avec journal Hibernate : **9 requêtes** au
    total, dont **7 pour le tableau de bord** (année active, enseignant, enseignements,
    effectifs par classe, évaluations, notes détaillées par évaluation et inscription,
    séances du jour) et 2 pour le profil de la topbar, aucune requête par classe ou par
    séance ;
  - application arrêtée après vérification ; base de démo intacte (`22 395` notes,
    `1 248` élèves et inscriptions, `1 245` liens parent-élève, `2 567` utilisateurs,
    `1 244` parents).
- **Étape 12 — tableaux de bord élève et parent (écrans 08 et 09)** :
  - comparaison visuelle en 1600×1000 avec les maquettes 08 et 09, sans erreur console
    et sans débordement (`1600 × 1000`) : 4 cartes KPI `299 × 127 px` et grille
    `739 / 493 px` côté élève ; deux cartes enfant `616 × 149 px` et tableau des notes
    côté parent ;
  - **élève Lina** : `Bonjour Lina`, `3AC-2 · Massar R132056718`, topbar
    `Élève · 3AC-2` (avatar `LB`), moyenne `14,31`, rang `4e / 32`, évolution
    `▲ 2 places` (rang précédent de démo `6`), absences `2` libellées
    `demi-journées, dont 1 justifiée`, prochain devoir `Physique-Chimie` le
    `mardi 15 décembre` ; 4 dernières notes (Mathématiques 16, Physique-Chimie 15,
    Français 13,5, Histoire-Géographie 9,5) et 4 cours du lundi (`08:30` Mathématiques ·
    Salle 12, `09:30` Français · Salle 12, `10:30` Anglais · Salle 05, `14:30`
    Sciences de la vie et de la Terre · Labo 2) ; bouton `Voir mon bulletin` →
    `/eleve/bulletins` ;
  - **parent Khalid** : `Bonjour M. Benali`, `Suivi de vos enfants · Semestre 1`,
    cartes Lina (`3AC-2 · Collège`, `14,31 / 20`, `Rang 4e sur 32`) et Adam
    (`1AC-1 · Collège`, `13,20 / 20`, `Rang 12e sur 35`), `1 absence non justifiée`
    pour chacun selon la base ; avatars `LB` vert et `AB` sarcelle avec initiales
    blanches (`rgb(255, 255, 255)`) ; `Dernières notes de Lina` (Mathématiques 16,
    Physique-Chimie 15, Français 13,5 avec dates `10 déc.`, `9 déc.`, `8 déc.`) et lien
    `Ouvrir le bulletin` → `/parent/bulletins/1` ;
  - écarts assumés avec les maquettes : recherche globale masquée pour les rôles non
    admin, moyenne de Lina `14,31` au lieu de `14,50`, Adam en `1AC-1 · Collège` au lieu
    de `6AEP-3 · Primaire`, libellés complets des matières issus de la base, troisième
    note du parent `Français` (dernière note réelle) et absence non justifiée affichée
    aussi pour Lina (la base en contient une pour chaque enfant) ;
  - valeurs vérifiées identiques aux bulletins (`BulletinService`) : Lina `14,31` et
    `4e / 32`, Adam `13,20` et `12e / 35` ; application arrêtée après comparaison.
- **Étape 13 — revue de sécurité, documentation et clone neuf** :
  - **secrets** : scan de tous les objets Git (284 blobs au moment de la revue, toutes
    branches) à la recherche des valeurs réelles de `.env`, de clés privées et de motifs
    de jetons : **0 résultat** ; `.env` absent de tous les commits ; `.env.example` ne
    contient que des exemples ;
  - **HTTP réel** après correctifs : `Set-Cookie: JSESSIONID=…; Path=/; HttpOnly;
    SameSite=Lax` (sans `Secure` en local HTTP avec `SESSION_COOKIE_SECURE=false`) ;
    en-têtes présents sur `/login` et `/admin` : CSP `default-src 'self'; base-uri
    'self'; object-src 'none'; frame-ancestors 'none'; form-action 'self'; script-src
    'self'; style-src 'self' 'unsafe-inline'; img-src 'self' data:; font-src 'self';
    connect-src 'self'`, `Referrer-Policy: no-referrer`, `Permissions-Policy:
    camera=(), microphone=(), geolocation=()`, `X-Frame-Options: DENY`,
    `X-Content-Type-Options: nosniff`, `Cache-Control: no-store` ;
  - **pages d'erreur réelles** : `/page-inconnue` et `/admin/eleves/99999999/modifier`
    en 404 avec HTML propre « Page introuvable », `/admin` avec un compte `ELEVE` en
    403 avec HTML propre « Accès refusé », sans `timestamp`, `Whitelabel`, trace ni URL
    interne ; navigation admin/enseignant sous CSP sans erreur console Chrome ;
  - **autorisation et CSRF** : revue des règles d'URL et des contrôles de services
    (enseignant limité à ses classes/matières, parent à ses enfants, élève à son
    bulletin, inscriptions vérifiées) ; tests CSRF et 403 existants verts ;
  - **clone neuf** : clone de la branche `feature/securite-documentation` dans un
    dossier temporaire, `.env` dédié avec base `gestion_scolaire_clone_verify` et port
    `8082`, `./mvnw -B verify` → **220 tests, BUILD SUCCESS** ; démarrage du clone,
    Flyway V1 à V3 puis initialisation des données de démo dans la base séparée
    (`22 395` notes, `1 248` élèves/inscriptions, `1 245` liens, `2 567` utilisateurs,
    `1 244` parents), connexion admin 302 vers `/admin`, `/admin` en 200 avec `1 248`
    et CSP ; base de démo locale inchangée avant/après (`22 395 / 1 248 / 1 248 / 1 245
    / 2 567 / 1 244`), base clone supprimée, dossier clone supprimé et application
    arrêtée. Remarque d'installation : attendre les logs `Comptes de démonstration créés`
    et `Données de démonstration créées` avant la première connexion ;
  - **GitHub Actions** : workflow `.github/workflows/ci.yml` (JDK 21 Temurin,
    `mvn -B verify`) créé mais **non exécuté** tant qu'aucun push n'est fait.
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
branche `feature/dashboard-admin`, puis ceux du tableau de bord enseignant à l'étape 11
sur la branche `feature/dashboard-enseignant`. Le correctif d'appariement de la tendance
et d'ordre des classes a été ajouté sur la branche `fix/dashboard-enseignant`. Les tests
des tableaux de bord élève et parent ont été ajoutés à l'étape 12 sur la branche
`feature/dashboards-eleve-parent`. L'étape 13 a été réalisée sur la branche
`feature/securite-documentation` avec les commits `fix:` séparés `31593ff`, `2c0ccda`
et `c4aac84`, le commit de documentation/CI `36e8962` et la mise à jour finale de ce
rapport.
