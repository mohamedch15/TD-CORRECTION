package fr.miage.td2.service;

import fr.miage.td2.model.*;
import fr.miage.td2.repository.ReservationRepository;
import fr.miage.td2.repository.SalleRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/*
 * Intérêt de la couche service : les RÈGLES MÉTIER (salle disponible, capacité, quota, doublons)
 * sont écrites ICI une seule fois. Si le contrôleur appelait directement le repository,
 * il faudrait recopier ces règles partout où l'on crée une réservation.
 *
 * Schéma d'une règle métier :
 *     if (règle violée) { throw new IllegalArgumentException("message clair"); }
 * -> le code s'arrête, le save() n'est jamais atteint, le contrôleur attrape l'exception
 *    et affiche le message dans la page.
 */
@Service
public class ReservationService {

    private final ReservationRepository reservationRepository;
    private final SalleRepository salleRepository;

    // Limite CONFIGURABLE lue dans application.properties (reservation.max.par.jour=2)
    @Value("${reservation.max.par.jour}")
    private int maxParJour;

    public ReservationService(ReservationRepository reservationRepository, SalleRepository salleRepository) {
        this.reservationRepository = reservationRepository;
        this.salleRepository = salleRepository;
    }

    public List<Reservation> listerToutes() {
        return reservationRepository.findAllByOrderByDateReservationDesc();
    }

    public Reservation trouver(Long id) {
        return reservationRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Réservation introuvable : " + id));
    }

    // ====================== SOUMETTRE (avec toutes les règles) ======================
    public Reservation soumettre(Reservation r) {
        Salle salle = salleRepository.findById(r.getSalleId())
                .orElseThrow(() -> new IllegalArgumentException("Salle introuvable"));

        if (r.getDateReservation() == null) {
            throw new IllegalArgumentException("La date est obligatoire.");
        }

        // Règle 1 : une salle Fermée ou En travaux ne reçoit pas de nouvelles réservations
        if (salle.getStatut() != StatutSalle.DISPONIBLE) {
            throw new IllegalArgumentException("La salle " + salle.getNom() + " est "
                    + salle.getStatut().getLibelle() + " : aucune réservation possible.");
        }

        // Règle 2 : pas plus de participants que la capacité
        if (r.getNbParticipants() > salle.getCapacite()) {
            throw new IllegalArgumentException("Trop de participants (" + r.getNbParticipants()
                    + ") : capacité de la salle = " + salle.getCapacite() + ".");
        }

        // Règle 3 : pas de DOUBLON (même email, même salle, même jour, réservation encore active)
        // Une réservation ANNULÉE ne compte pas : on peut re-réserver.
        boolean doublon = reservationRepository.existsByEmailIgnoreCaseAndSalleIdAndDateReservationAndStatutIn(
                r.getEmail(), r.getSalleId(), r.getDateReservation(),
                List.of(StatutReservation.EN_ATTENTE, StatutReservation.CONFIRMEE));
        if (doublon) {
            throw new IllegalArgumentException("Vous avez déjà une réservation sur cette salle ce jour-là.");
        }

        // Règle 4 : QUOTA configurable (@Value) de réservations confirmées par jour
        verifierQuota(r);

        // Tout est bon : c'est le SERVICE qui fixe le statut (pas l'utilisateur)
        r.setStatut(StatutReservation.EN_ATTENTE);
        return reservationRepository.save(r);
    }

    // ====================== CONFIRMER / ANNULER ======================
    @Transactional
    public void confirmer(Long id) {
        Reservation r = trouver(id);
        verifierQuota(r);                         // on revérifie au moment de CONFIRMER
        r.setStatut(StatutReservation.CONFIRMEE);
        reservationRepository.save(r);
    }

    @Transactional
    public void annuler(Long id) {
        Reservation r = trouver(id);
        r.setStatut(StatutReservation.ANNULEE);
        reservationRepository.save(r);
    }

    // Règle écrite UNE fois, utilisée à 2 endroits (méthode privée)
    private void verifierQuota(Reservation r) {
        long confirmees = reservationRepository.countBySalleIdAndDateReservationAndStatut(
                r.getSalleId(), r.getDateReservation(), StatutReservation.CONFIRMEE);
        if (confirmees >= maxParJour) {
            throw new IllegalArgumentException("Quota atteint : déjà " + confirmees
                    + " réservation(s) confirmée(s) ce jour-là (max " + maxParJour + ").");
        }
    }

    // Exemple de statistique via @Query
    public double moyenneParticipantsConfirmees() {
        Double m = reservationRepository.moyenneParticipants(StatutReservation.CONFIRMEE);
        return m == null ? 0.0 : m;
    }
}
