package fr.miage.td2.model;

import jakarta.persistence.*;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/*
 * ENTITÉ JPA : Hibernate transforme cette classe en TABLE.
 *   classe -> table "salle"   |   attribut -> colonne   |   un objet -> une ligne
 *
 * Les annotations sont sur les ATTRIBUTS : une méthode getXxx() sans attribut (ex : getAncienneteRenovationJours)
 * n'est PAS une colonne -> c'est une valeur calculée.
 */
@Entity
// @Table(name = "salles")   // optionnel : si l'énoncé impose un nom de table différent
public class Salle {

    @Id                                                    // clé primaire
    @GeneratedValue(strategy = GenerationType.IDENTITY)    // la base génère 1, 2, 3... (on ne le choisit jamais)
    private Long id;

    @Column(nullable = false)                              // colonne NOT NULL
    private String nom;

    private String batiment;                               // sans annotation : colonne normale, nullable

    private int capacite;                                  // int : jamais null (0 par défaut)

    /*
     * @Enumerated(EnumType.STRING) : stocke le MOT ("AMPHI").
     * Par défaut (ORDINAL) Hibernate stocke la POSITION (0, 1, 2) : si on ajoute une valeur au milieu
     * de l'enum, toutes les données changent de sens. -> TOUJOURS mettre STRING.
     */
    @Enumerated(EnumType.STRING)
    private TypeSalle type;

    @Enumerated(EnumType.STRING)
    private StatutSalle statut;

    // Le formulaire HTML <input type="date"> envoie "2026-11-28" : ISO.DATE permet à Spring de le comprendre
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate dateRenovation;

    // Constructeur vide OBLIGATOIRE : Hibernate et les formulaires font "new Salle()" puis les setters
    public Salle() { }

    /*
     * Valeur CALCULÉE (bonus) : nombre de jours depuis la rénovation.
     * Dans Thymeleaf : ${s.ancienneteRenovationJours}  (Thymeleaf appelle le getter)
     */
    public long getAncienneteRenovationJours() {
        if (dateRenovation == null) {
            return Long.MAX_VALUE;          // jamais rénovée = "très ancienne"
        }
        return ChronoUnit.DAYS.between(dateRenovation, LocalDate.now());
    }

    public boolean isDisponible() {
        return statut == StatutSalle.DISPONIBLE;      // les enums se comparent avec ==
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }
    public String getBatiment() { return batiment; }
    public void setBatiment(String batiment) { this.batiment = batiment; }
    public int getCapacite() { return capacite; }
    public void setCapacite(int capacite) { this.capacite = capacite; }
    public TypeSalle getType() { return type; }
    public void setType(TypeSalle type) { this.type = type; }
    public StatutSalle getStatut() { return statut; }
    public void setStatut(StatutSalle statut) { this.statut = statut; }
    public LocalDate getDateRenovation() { return dateRenovation; }
    public void setDateRenovation(LocalDate dateRenovation) { this.dateRenovation = dateRenovation; }
}
