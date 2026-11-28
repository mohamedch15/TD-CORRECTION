package fr.miage.td1.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

/*
 * Simple classe Java (POJO) : PAS d'@Entity ici, car on utilise JDBC / JdbcTemplate (pas JPA).
 * C'est nous qui transformons une ligne SQL en objet Membre (le "mapping").
 *
 * Correspondance Java (camelCase)  <->  SQL (snake_case) :
 *   dateInscription  <-> date_inscription
 *   derniereVisite   <-> derniere_visite
 *   nbRetards        <-> nb_retards
 */
public class Membre {

    private Long id;
    private String nom;
    private String email;
    private boolean actif;                 // boolean -> getter isActif()
    private LocalDate dateInscription;     // DATE      -> LocalDate
    private LocalDateTime derniereVisite;  // TIMESTAMP -> LocalDateTime
    private Integer nbRetards;             // ⭐ Integer (et pas int) : peut valoir null = "non renseigné"

    public Membre() { }                    // constructeur vide (utile pour le mapping et pour Jackson/JSON)

    public Membre(String nom, String email, boolean actif, LocalDate dateInscription,
                  LocalDateTime derniereVisite, Integer nbRetards) {
        this.nom = nom;
        this.email = email;
        this.actif = actif;
        this.dateInscription = dateInscription;
        this.derniereVisite = derniereVisite;
        this.nbRetards = nbRetards;
    }

    /*
     * Valeur CALCULÉE (pas de colonne en base) : ancienneté en jours.
     * Pourquoi calculée ? Une ancienneté stockée serait fausse dès le lendemain ;
     * la date d'inscription, elle, ne change jamais.
     * ChronoUnit.DAYS.between(a, b) = nombre de jours entre a et b
     * (ChronoUnit.YEARS / MONTHS pour des années / mois).
     */
    public long getAncienneteJours() {
        if (dateInscription == null) {
            return 0;
        }
        return ChronoUnit.DAYS.between(dateInscription, LocalDate.now());
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public boolean isActif() { return actif; }
    public void setActif(boolean actif) { this.actif = actif; }
    public LocalDate getDateInscription() { return dateInscription; }
    public void setDateInscription(LocalDate dateInscription) { this.dateInscription = dateInscription; }
    public LocalDateTime getDerniereVisite() { return derniereVisite; }
    public void setDerniereVisite(LocalDateTime derniereVisite) { this.derniereVisite = derniereVisite; }
    public Integer getNbRetards() { return nbRetards; }
    public void setNbRetards(Integer nbRetards) { this.nbRetards = nbRetards; }
}
