package fr.miage.td2.controller;

import fr.miage.td2.model.Creneau;
import fr.miage.td2.model.Reservation;
import fr.miage.td2.model.Salle;
import fr.miage.td2.service.ReservationService;
import fr.miage.td2.service.SalleService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/reservations")     // préfixe commun à toutes les URL de ce contrôleur
public class ReservationController {

    private final ReservationService reservationService;
    private final SalleService salleService;

    public ReservationController(ReservationService reservationService, SalleService salleService) {
        this.reservationService = reservationService;
        this.salleService = salleService;
    }

    @ModelAttribute("creneaux")
    public Creneau[] creneaux() { return Creneau.values(); }

    // GET /reservations
    @GetMapping
    public String liste(Model model) {
        return afficherListe(model);
    }

    /*
     * Formulaire ouvert DEPUIS LA LISTE DES SALLES : lien  /reservations/nouvelle?salleId=2
     * @RequestParam Long salleId : lit la valeur après le "?"
     */
    @GetMapping("/nouvelle")
    public String formulaire(@RequestParam Long salleId, Model model) {
        Reservation r = new Reservation();
        r.setSalleId(salleId);                         // la salle est déjà choisie
        model.addAttribute("reservation", r);
        model.addAttribute("salle", salleService.trouver(salleId));
        return "reservation-form";
    }

    // POST /reservations : réception du formulaire, avec gestion des erreurs métier
    @PostMapping
    public String soumettre(@ModelAttribute("reservation") Reservation reservation, Model model) {
        try {
            reservationService.soumettre(reservation);
            return "redirect:/reservations";                    // ✅ succès -> redirect (PRG)
        } catch (IllegalArgumentException e) {
            model.addAttribute("erreur", e.getMessage());       // ❌ règle violée -> message
            model.addAttribute("salle", salleService.trouver(reservation.getSalleId()));
            return "reservation-form";                          // on réaffiche (la saisie est conservée)
        }
    }

    @PostMapping("/{id}/confirmer")
    public String confirmer(@PathVariable Long id, Model model) {
        try {
            reservationService.confirmer(id);
            return "redirect:/reservations";
        } catch (IllegalArgumentException e) {
            model.addAttribute("erreur", e.getMessage());
            return afficherListe(model);
        }
    }

    @PostMapping("/{id}/annuler")
    public String annuler(@PathVariable Long id) {
        reservationService.annuler(id);
        return "redirect:/reservations";
    }

    // Prépare la page liste (utilisée à 2 endroits)
    private String afficherListe(Model model) {
        // Dictionnaire id -> nom de salle, pour afficher "Amphi A" au lieu de "1"
        // (les entités sont indépendantes : la réservation ne connaît que salleId)
        Map<Long, String> nomsSalles = salleService.listerToutes().stream()
                .collect(Collectors.toMap(Salle::getId, Salle::getNom));
        model.addAttribute("reservations", reservationService.listerToutes());
        model.addAttribute("nomsSalles", nomsSalles);
        model.addAttribute("moyenneParticipants", reservationService.moyenneParticipantsConfirmees());
        return "reservations";
    }
}
