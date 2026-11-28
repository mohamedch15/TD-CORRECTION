package fr.miage.td2.controller;

import fr.miage.td2.model.Salle;
import fr.miage.td2.model.StatutSalle;
import fr.miage.td2.model.TypeSalle;
import fr.miage.td2.service.SalleService;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

/*
 * @Controller (et PAS @RestController) : le String renvoyé est le NOM d'une page Thymeleaf
 *   return "salles";  ->  src/main/resources/templates/salles.html
 *   return "redirect:/salles";  ->  le navigateur refait un GET sur /salles
 *
 * Le rôle d'une méthode de contrôleur, toujours le même :
 *   1. recevoir la requête (URL + paramètres)
 *   2. appeler le service
 *   3. poser les données dans le Model   (model.addAttribute("nom", valeur)  <->  ${nom} dans la page)
 *   4. choisir la page
 *
 * GET = afficher (lire)          POST = modifier (ajouter, enregistrer, supprimer)
 */
@Controller
public class SalleController {

    private static final String SESSION_TYPE = "dernierType";    // clé dans la session

    private final SalleService salleService;

    @Value("${salle.renovation.min}")                            // bonus (rouge)
    private long renovationMin;

    public SalleController(SalleService salleService) {
        this.salleService = salleService;
    }

    /*
     * @ModelAttribute sur une MÉTHODE : Spring l'appelle avant CHAQUE méthode de ce contrôleur
     * et met le résultat dans le Model. Pratique pour remplir les <select> de toutes les pages.
     */
    @ModelAttribute("types")
    public TypeSalle[] types() { return TypeSalle.values(); }

    @ModelAttribute("statuts")
    public StatutSalle[] statuts() { return StatutSalle.values(); }

    @GetMapping("/")
    public String accueil() {
        return "redirect:/salles";
    }

    /*
     * LISTE + RECHERCHE MULTI-CRITÈRES + SESSION + BONUS
     * URL possibles :  /salles    ou    /salles?type=TD&statut=DISPONIBLE&nom=10
     * @RequestParam(required = false) : paramètre facultatif ; absent ou vide -> null
     * Spring convertit tout seul le texte "TD" en TypeSalle.TD
     */
    @GetMapping("/salles")
    public String liste(@RequestParam(required = false) TypeSalle type,
                        @RequestParam(required = false) StatutSalle statut,
                        @RequestParam(required = false) String nom,
                        HttpSession session,                     // Spring fournit la session du visiteur
                        Model model) {

        /*
         * HttpSession : HTTP est SANS ÉTAT (le serveur oublie tout entre 2 requêtes).
         * La session = une "case mémoire" PAR VISITEUR, retrouvée grâce au cookie JSESSIONID.
         *   setAttribute(cle, valeur) : ranger | getAttribute(cle) : reprendre (Object, null si absent)
         *   removeAttribute(cle) : oublier    | invalidate() : tout effacer
         * Règle demandée : type saisi -> on le mémorise ; rien saisi -> on reprend celui de la session.
         */
        if (type != null) {
            session.setAttribute(SESSION_TYPE, type);
        } else {
            type = (TypeSalle) session.getAttribute(SESSION_TYPE);   // cast obligatoire (getAttribute renvoie Object)
        }

        model.addAttribute("salles", salleService.rechercher(type, statut, nom));
        model.addAttribute("typeChoisi", type);              // pour pré-sélectionner le <select>
        model.addAttribute("statutChoisi", statut);
        model.addAttribute("nomSaisi", nom);                 // pour ré-afficher le texte saisi
        model.addAttribute("moyennes", salleService.moyenneReservationsParType());
        model.addAttribute("parStatut", salleService.nombreSallesParStatut());
        model.addAttribute("renovationMin", renovationMin);  // bonus
        return "salles";
    }

    // Oublier le filtre mémorisé
    @GetMapping("/salles/reset")
    public String reinitialiser(HttpSession session) {
        session.removeAttribute(SESSION_TYPE);
        return "redirect:/salles";
    }

    // Formulaire VIDE (ajout)
    @GetMapping("/salles/nouvelle")
    public String formulaireAjout(Model model) {
        model.addAttribute("salle", new Salle());            // objet vide que le formulaire va remplir
        return "salle-form";
    }

    // Formulaire PRÉ-REMPLI (modification) : /salles/3/modifier -> @PathVariable lit le 3
    @GetMapping("/salles/{id}/modifier")
    public String formulaireModification(@PathVariable Long id, Model model) {
        model.addAttribute("salle", salleService.trouver(id));
        return "salle-form";
    }

    /*
     * Réception du formulaire (ajout ET modification).
     * @ModelAttribute Salle salle : Spring fait new Salle() puis appelle les setters
     * avec les champs du formulaire (name="nom" -> setNom(...)).
     * La différence ajout / modification = le champ caché "id".
     */
    @PostMapping("/salles")
    public String enregistrer(@ModelAttribute("salle") Salle salle, Model model) {
        try {
            salleService.enregistrer(salle);
            // ⭐ PRG (Post / Redirect / Get) : après un POST réussi, on REDIRIGE.
            // Sinon un F5 renverrait le formulaire et créerait un doublon.
            return "redirect:/salles";
        } catch (IllegalArgumentException e) {
            // Erreur métier : on réaffiche le formulaire (PAS de redirect, sinon on perd le message et la saisie)
            model.addAttribute("erreur", e.getMessage());
            return "salle-form";
        }
    }

    // Suppression en POST (un GET ne doit JAMAIS modifier les données)
    @PostMapping("/salles/{id}/supprimer")
    public String supprimer(@PathVariable Long id) {
        salleService.supprimer(id);
        return "redirect:/salles";
    }
}
