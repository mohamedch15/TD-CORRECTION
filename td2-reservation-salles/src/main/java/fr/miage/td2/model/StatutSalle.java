package fr.miage.td2.model;

/*
 * Enum AVEC un libellé lisible.
 * Utile quand l'énoncé écrit des valeurs avec espaces ou accents ("Fermée", "En travaux").
 * En base on stocke DISPONIBLE / FERMEE / TRAVAUX ; à l'écran on affiche le libellé :
 *   Thymeleaf : ${s.statut.libelle}  -> "En travaux"
 */
public enum StatutSalle {
    DISPONIBLE("Disponible"),
    FERMEE("Fermée"),
    TRAVAUX("En travaux");

    private final String libelle;

    // Constructeur d'enum (toujours privé) : appelé une fois pour chaque valeur ci-dessus
    StatutSalle(String libelle) {
        this.libelle = libelle;
    }

    public String getLibelle() {
        return libelle;
    }
}
