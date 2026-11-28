package fr.miage.td1.controller;

import fr.miage.td1.model.Membre;
import fr.miage.td1.service.MembreService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.IntSummaryStatistics;
import java.util.List;
import java.util.Map;

/*
 * @RestController = @Controller + @ResponseBody :
 * ce que renvoie la méthode est envoyé TEL QUEL au navigateur, converti en JSON (Jackson).
 * (Avec @Controller "simple", le String renvoyé serait le NOM d'une page Thymeleaf : voir TD 2.)
 *
 * Tester :
 *   - GET  : dans le navigateur (ex : http://localhost:8080/membres/fideles)
 *   - POST / PUT / DELETE : avec Postman, ou curl :
 *       curl -X POST http://localhost:8080/membres -H "Content-Type: application/json" \
 *            -d '{"nom":"Zoe","email":"zoe@miage.fr","actif":true,"dateInscription":"2021-01-01","nbRetards":1}'
 */
@RestController
public class MembreRestController {

    private final MembreService membreService;

    public MembreRestController(MembreService membreService) {
        this.membreService = membreService;
    }

    // ---------------- CRUD REST ----------------

    @GetMapping("/membres")                                   // liste -> JSON [ {...}, {...} ]
    public List<Membre> lister() {
        return membreService.listerTous();
    }

    @GetMapping("/membres/{id}")                              // {id} lu par @PathVariable
    public Membre unMembre(@PathVariable Long id) {
        return membreService.trouver(id);
    }

    @GetMapping("/membres/recherche")                         // /membres/recherche?nom=Alice  -> @RequestParam
    public List<Membre> parNom(@RequestParam String nom) {
        return membreService.listerTous().stream()
                .filter(m -> m.getNom().equalsIgnoreCase(nom)).toList();
    }

    @PostMapping("/membres")                                  // @RequestBody : le JSON envoyé -> objet Membre
    @ResponseStatus(HttpStatus.CREATED)                       // code HTTP 201
    public void ajouter(@RequestBody Membre membre) {
        membreService.ajouter(membre);
    }

    @PutMapping("/membres/{id}")
    public void modifier(@PathVariable Long id, @RequestBody Membre membre) {
        membreService.modifier(id, membre);
    }

    @DeleteMapping("/membres/{id}")
    public void supprimer(@PathVariable Long id) {
        membreService.supprimer(id);
    }

    // ---------------- Fonctionnalités "examen" ----------------

    @GetMapping("/membres/fideles")                           // Q2 (filtre avec @Value)
    public List<Membre> fideles() {
        return membreService.membresFideles();
    }

    @GetMapping("/membres/fideles/sql")                       // Q2 version SQL
    public List<Membre> fidelesSql() {
        return membreService.membresFidelesSql();
    }

    @GetMapping("/membres/fideles/tries")                     // Q3 (tri décroissant)
    public List<Membre> fidelesTries() {
        return membreService.membresFidelesTries();
    }

    @GetMapping("/membres/actifs/par-visite")                 // Q3 (tri date décroissante, null à la fin)
    public List<Membre> parVisite() {
        return membreService.actifsParDerniereVisite();
    }

    @GetMapping("/membres/a-relancer")
    public List<Membre> aRelancer() {
        return membreService.membresARelancer();
    }

    // Q4 : endpoint "déjà fourni" à l'examen -> il suffit d'appeler la méthode du service
    @GetMapping("/stats/moyenne-retards")                     // renvoie juste un nombre : 2.75
    public double moyenneRetards() {
        return membreService.moyenneRetards();
    }

    @GetMapping("/stats/moyenne-retards/sql")
    public double moyenneRetardsSql() {
        return membreService.moyenneRetardsSql();
    }

    @GetMapping("/stats/retards")                             // {"count":4,"sum":11,"min":0,"average":2.75,"max":5}
    public IntSummaryStatistics stats() {
        return membreService.statistiquesRetards();
    }

    @GetMapping("/stats/moyenne-par-statut")                  // {"true":2.0,"false":5.0}
    public Map<Boolean, Double> moyenneParStatut() {
        return membreService.moyenneRetardsParStatut();
    }

    // ---------------- Gestion des erreurs ----------------
    // Si le service lance IllegalArgumentException -> réponse HTTP 400 avec le message (au lieu d'une erreur 500)
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<String> erreur(IllegalArgumentException e) {
        return ResponseEntity.badRequest().body(e.getMessage());
    }
}
