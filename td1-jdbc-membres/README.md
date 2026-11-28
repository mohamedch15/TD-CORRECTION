# TD 1 — Gestion des membres : JDBC classique → JdbcTemplate

> Prépare **l'exercice 1** de l'examen (même structure : 2024, 2025 « clients », 2026 « utilisateurs serveur »).

## Énoncé du TD
On maintient une application de gestion des **membres** d'une médiathèque (table unique `membres`).

1. **Comprendre et commenter** le DAO écrit en JDBC classique : signaler les parties à risque.
2. **Lister les membres fidèles** : membres **actifs** dont l'ancienneté dépasse `membre.fidelite.min` (en jours, `application.properties`). Indication : `@Value`.
3. **Trier** les fidèles par ancienneté décroissante, puis les actifs par **dernière visite décroissante** (détecter les inactifs).
4. Calculer dans le service le **nombre moyen de retards**, en **ignorant les entrées non renseignées**. Endpoint : `/stats/moyenne-retards`.
5. **Remplacer JDBC classique par JdbcTemplate**, en conservant toutes les opérations sur la table `membres`.

## Correction : où se trouve chaque réponse

| Q | Fichier | Méthode |
|---|---|---|
| 1 | `dao/MembreDaoJdbc.java` | commentaires `⚠️ À L'EXAMEN` |
| 2 | `service/MembreService.java` | `membresFideles()` (streams) / `membresFidelesSql()` (SQL) |
| 3 | `service/MembreService.java` | `membresFidelesTries()`, `actifsParDerniereVisite()` |
| 4 | `service/MembreService.java` | `moyenneRetards()` / `moyenneRetardsSql()` |
| 5 | `dao/MembreDaoJdbcTemplate.java` | toutes (`@Primary`) |

```
src/main/java/fr/miage/td1/
├── Td1Application.java
├── model/Membre.java                 POJO (pas d'@Entity), Integer pour nbRetards, ancienneté calculée
├── dao/MembreDao.java                interface (les opérations)
├── dao/MembreDaoJdbc.java            AVANT : JDBC classique, problèmes commentés
├── dao/MembreDaoJdbcTemplate.java    APRÈS : JdbcTemplate + RowMapper (@Primary)
├── service/MembreService.java        @Value, filtres, tris, moyennes, groupingBy
└── controller/MembreRestController.java   @RestController : CRUD + endpoints
src/main/resources/
├── application.properties
├── schema.sql      (CREATE TABLE membres)
└── data.sql        (5 membres + résultats attendus en commentaire)
```

## Tester (navigateur, application lancée)

| URL | Résultat attendu (au 28/11/2026) |
|---|---|
| http://localhost:8080/membres | les 5 membres en JSON |
| http://localhost:8080/membres/fideles | Alice, David, Emma (Bob trop récent, Chloe inactive) |
| http://localhost:8080/membres/fideles/tries | Emma, Alice, David |
| http://localhost:8080/membres/actifs/par-visite | Alice, Emma, Bob, David (jamais venu → à la fin) |
| http://localhost:8080/stats/moyenne-retards | `2.75` = (2+5+0+4)/4 ; Bob (NULL) ignoré |
| http://localhost:8080/stats/retards | count, sum, min, max, average |
| http://localhost:8080/h2-console | URL `jdbc:h2:mem:td1`, user `sa` |

**Basculer sur la version JDBC classique** pour comparer : dans `MembreService`, écrire `public MembreService(@Qualifier("membreDaoJdbc") MembreDao membreDao)`. Les résultats doivent être identiques.
