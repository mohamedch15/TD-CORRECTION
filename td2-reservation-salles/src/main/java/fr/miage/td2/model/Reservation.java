package fr.miage.td2.model;

import jakarta.persistence.*;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

/*
 * Entités INDÉPENDANTES (comme demandé à l'examen) : PAS de @ManyToOne vers Salle.
 * La réservation garde seulement l'ID de la salle (Long salleId) -> colonne salle_id.
 *
 * (Pour info, la version "avec relation" serait :
 *     @ManyToOne @JoinColumn(name = "salle_id") private Salle salle;
 *  Ne l'utilise que si l'énoncé le demande.)
 */
@Entity
public class Reservation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nomResponsable;

    @Column(nullable = false)
    private String email;

    @Column(nullable = false)
    private Long salleId;

    @Enumerated(EnumType.STRING)
    private Creneau creneau;

    // Ici c'est l'UTILISATEUR qui choisit la date dans le formulaire -> @DateTimeFormat nécessaire
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate dateReservation;

    private int nbParticipants;

    @Enumerated(EnumType.STRING)
    private StatutReservation statut;      // rempli par le SERVICE, pas par l'utilisateur

    public Reservation() { }

    // Pour la vue : ${r.enAttente}  (getter d'un boolean = isXxx)
    public boolean isEnAttente() {
        return statut == StatutReservation.EN_ATTENTE;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getNomResponsable() { return nomResponsable; }
    public void setNomResponsable(String nomResponsable) { this.nomResponsable = nomResponsable; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public Long getSalleId() { return salleId; }
    public void setSalleId(Long salleId) { this.salleId = salleId; }
    public Creneau getCreneau() { return creneau; }
    public void setCreneau(Creneau creneau) { this.creneau = creneau; }
    public LocalDate getDateReservation() { return dateReservation; }
    public void setDateReservation(LocalDate dateReservation) { this.dateReservation = dateReservation; }
    public int getNbParticipants() { return nbParticipants; }
    public void setNbParticipants(int nbParticipants) { this.nbParticipants = nbParticipants; }
    public StatutReservation getStatut() { return statut; }
    public void setStatut(StatutReservation statut) { this.statut = statut; }
}
