package fr.miage.td2.model;

public enum StatutReservation {
    EN_ATTENTE("En attente"),
    CONFIRMEE("Confirmée"),
    ANNULEE("Annulée");

    private final String libelle;

    StatutReservation(String libelle) { this.libelle = libelle; }

    public String getLibelle() { return libelle; }
}
