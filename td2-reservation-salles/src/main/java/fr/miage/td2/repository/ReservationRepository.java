package fr.miage.td2.repository;

import fr.miage.td2.model.Reservation;
import fr.miage.td2.model.StatutReservation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    // Pour la moyenne par salle
    long countBySalleId(Long salleId);

    // Pour la règle "quota" : nb de réservations d'une salle, à une date, avec un statut
    long countBySalleIdAndDateReservationAndStatut(Long salleId, LocalDate date, StatutReservation statut);

    // Pour la règle "pas de doublon" : existe-t-il déjà une réservation de cet email, sur cette salle,
    // à cette date, avec un des statuts donnés ?   (In = statut IN (...), IgnoreCase = sans tenir compte des majuscules)
    boolean existsByEmailIgnoreCaseAndSalleIdAndDateReservationAndStatutIn(
            String email, Long salleId, LocalDate date, Collection<StatutReservation> statuts);

    List<Reservation> findBySalleId(Long salleId);

    // Toutes, les plus récentes d'abord
    List<Reservation> findAllByOrderByDateReservationDesc();

    // Supprimer les réservations d'une salle (à appeler dans une méthode @Transactional)
    void deleteBySalleId(Long salleId);

    // Exemple de @Query qui renvoie un nombre : moyenne des participants (AVG ignore les NULL)
    @Query("SELECT AVG(r.nbParticipants) FROM Reservation r WHERE r.statut = :statut")
    Double moyenneParticipants(StatutReservation statut);
}
