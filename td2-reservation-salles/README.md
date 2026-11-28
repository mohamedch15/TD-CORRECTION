# TD 2 — Réservation de salles : Spring MVC + JPA + Thymeleaf + Jetty

> Prépare **l'exercice 2** de l'examen (même structure : « événements », « formations », « accès serveurs »).

## Énoncé du TD
1. Créer le projet `td2-reservation-salles` (Spring Web, Thymeleaf, Spring Data JPA, H2) et le faire tourner avec **Jetty**.
2. Entités **indépendantes** :
   - **Salle** : nom, bâtiment, capacité, type (AMPHI / TD / TP), statut (Disponible / Fermée / En travaux), date de rénovation ;
   - **Reservation** : responsable, email, salle, créneau (MATIN / APRES_MIDI / SOIR), date, nombre de participants, statut (En attente / Confirmée / Annulée).
3. Un repository par entité.
4. Services :
   - nombre **moyen de réservations par salle, groupé par type** ;
   - règles : salle non disponible → refus ; participants ≤ capacité ; pas de doublon (même email, salle, jour) ; au plus `reservation.max.par.jour` réservations confirmées par salle et par jour ;
   - un **commentaire** sur l'intérêt de la couche service.
5. Contrôleurs (CRUD salles, réservations, confirmer / annuler).
6. Vues : liste des salles (type, statut), ajout, modification, suppression, **réserver depuis la liste**.
7. Tester.
8. **Recherche multi-critères** : type, statut, nom partiel (critères optionnels).
9. **HttpSession** : mémoriser le dernier type filtré et le pré-sélectionner.
10. **Bonus** : `salle.renovation.min` (jours) → salles rénovées récemment en **rouge** (`th:class`).

## Correction : où se trouve chaque réponse

| Q | Fichier(s) |
|---|---|
| 1 | `pom.xml` (exclusion Tomcat + Jetty), `application.properties` |
| 2 | `model/` : `TypeSalle`, `Creneau`, `StatutSalle`, `StatutReservation`, `Salle`, `Reservation` ; `data.sql` |
| 3 | `repository/SalleRepository.java`, `ReservationRepository.java` |
| 4 | `service/SalleService.java` (moyenne, commentaire), `service/ReservationService.java` (règles) |
| 5 | `controller/SalleController.java`, `controller/ReservationController.java` |
| 6 | `templates/salles.html`, `salle-form.html`, `reservation-form.html`, `reservations.html` |
| 8 | `SalleService.rechercher()` (streams) / `SalleRepository.rechercher()` (`@Query`) + formulaire GET de `salles.html` |
| 9 | `SalleController.liste()` (`HttpSession`) + `th:selected` |
| 10 | `Salle.getAncienneteRenovationJours()` + `@Value` dans `SalleController` + `th:class` |

## Plan de test

| # | Action | Attendu |
|---|---|---|
| 1 | Lancer | console : `Jetty started on port 8080` |
| 2 | http://localhost:8080 | redirection vers `/salles`, 4 salles ; Salle 101 et Salle 202 en **rouge** (rénovées il y a < 30 j) |
| 3 | Moyennes | AMPHI 2.00, TD 0.50, TP 0.00 |
| 4 | Ajouter / modifier / supprimer une salle | OK, pas de doublon à la modification |
| 5 | Réserver Salle 101, 25 participants | ✅ réservation en attente |
| 6 | Réserver Salle 101, 50 participants | ❌ « Trop de participants » |
| 7 | Labo 3 / Salle 202 | pas de lien « Réserver » (indisponibles) |
| 8 | bob@miage.fr sur Amphi A le 01/12/2026 | ❌ doublon |
| 9 | Confirmer la réservation de Bob | ✅ (2 confirmées sur Amphi A le 01/12) |
| 10 | Nouvelle réservation Amphi A le 01/12 | ❌ quota atteint (max 2) |
| 11 | Recherche type = TD | Salle 101, Salle 202 ; aller sur Réservations puis revenir → TD toujours sélectionné |
| 12 | Réinitialiser | 4 salles |
| 13 | http://localhost:8080/h2-console (`jdbc:h2:mem:salles`, `sa`) | `SELECT * FROM RESERVATION;` |
