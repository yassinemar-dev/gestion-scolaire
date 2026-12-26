# Phase de tests (à donner après l'étape 13)
Le développement est terminé. Ajoute les tests automatisés, UN groupe à la fois : écris, exécute, explique en français simple, commite (test: …), puis arrête-toi et attends « suivant ».

1. Unitaires (JUnit 5 + Mockito) : validation des notes (-0,5, 0, 20, 20,5, vide), moyenne pondérée (aucune note, coefficient nul, cas Lina = 14,31), règles d'inscription, hachage des mots de passe.
2. Données (@DataJpaTest + Testcontainers MySQL) : contraintes d'unicité et requêtes.
3. Web et sécurité (@WebMvcTest, spring-security-test) : accès anonyme refusé, redirection par rôle, CSRF.
4. Intégration (Spring Boot Test + MockMvc) : inscrire un élève, saisir des notes, consulter un bulletin ; 403 pour un parent sur un autre enfant et un enseignant sur une autre classe.
5. JaCoCo (`mvn verify`) et CI verte.

Si un test révèle un bug : montre-le-moi, corrige dans un commit fix: séparé, ne modifie jamais le test juste pour le faire passer.
À la fin, génère docs/rapport-tests.md avec les résultats réellement obtenus (nombre de tests, réussites, couverture, bugs trouvés) pour préparer la présentation.
