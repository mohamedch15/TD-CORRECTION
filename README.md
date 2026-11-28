# TD corrigés — Développement web en Java (Spring Boot)

**CHOUADRA Mohammed – M2 MIAGE** · Documentation autorisée pour l'examen

| Contenu | Pour l'examen | Où |
|---|---|---|
| 📘 **Aide-mémoire** : toutes les notions, syntaxes, pièges, checklist | exercices 1 et 2 | [`AIDE-MEMOIRE.md`](AIDE-MEMOIRE.md) |
| 🧪 **TD 1** : JDBC classique → JdbcTemplate, `@Value`, filtres, tris, moyennes, REST | **exercice 1** | [`td1-jdbc-membres/`](td1-jdbc-membres) |
| 🌐 **TD 2** : Spring MVC + JPA + Thymeleaf + Jetty, règles métier, recherche, session, bonus | **exercice 2** | [`td2-reservation-salles/`](td2-reservation-salles) |

Chaque fichier Java / HTML est **commenté ligne par ligne** : le « quoi » et le « pourquoi ».

## Comment s'en servir pendant l'examen
1. Lis la question, puis cherche la notion dans le **sommaire de l'aide-mémoire**.
2. Ouvre le fichier du TD indiqué et copie le modèle.
3. Adapte les noms (`Salle` → `Serveur`, `membres` → `utilisateurs`...).

## Correspondance « question d'examen → endroit du TD »

| Ce que demande l'examen | Où regarder |
|---|---|
| Cloner un dépôt Git, comprendre le projet | Aide-mémoire §6 |
| Commenter les parties à risque (JDBC) | `td1/.../dao/MembreDaoJdbc.java` (commentaires ⚠️) + Aide-mémoire §7 |
| Lister selon une valeur configurable (`@Value`) | `td1/.../service/MembreService.java` → `membresFideles()` |
| Trier par date / ancienneté décroissante | `MembreService` → `membresFidelesTries()`, `actifsParDerniereVisite()` |
| Moyenne en ignorant les valeurs non renseignées | `MembreService` → `moyenneRetards()` |
| Endpoint REST déjà fourni | `td1/.../controller/MembreRestController.java` → `/stats/moyenne-retards` |
| Remplacer JDBC par JdbcTemplate | `td1/.../dao/MembreDaoJdbcTemplate.java` (comparer avec `MembreDaoJdbc.java`) |
| Créer le projet + Jetty | `td2/pom.xml` + Aide-mémoire §1 et §10 |
| Entités + enums | `td2/.../model/` |
| Repositories | `td2/.../repository/` |
| Moyenne groupée + règles métier + commentaire « intérêt du service » | `td2/.../service/SalleService.java`, `ReservationService.java` |
| Contrôleurs (CRUD, redirect, erreurs) | `td2/.../controller/` |
| Vues Thymeleaf | `td2/src/main/resources/templates/` |
| Recherche multi-critères | `SalleService.rechercher()` + `SalleRepository.rechercher()` + `salles.html` |
| HttpSession (dernier filtre) | `SalleController.liste()` |
| Bonus rouge (`th:class`) | `Salle.getAncienneteRenovationJours()` + `salles.html` |

## Lancer un TD
IntelliJ → **File > Open** → `td1-jdbc-membres/pom.xml` (ou `td2-...`) → **Open as Project** → JDK 21 → ▶ sur la classe `...Application`.
