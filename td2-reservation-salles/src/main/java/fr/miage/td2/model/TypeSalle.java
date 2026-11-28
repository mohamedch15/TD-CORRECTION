package fr.miage.td2.model;

/*
 * ENUM = liste FERMÉE de valeurs.
 * Règle : dans l'énoncé, une liste entre parenthèses (ex : "type : AMPHI / TD / TP") -> une enum.
 * Pourquoi pas un String ? Avec un String on peut écrire "Amfi" par erreur ; avec une enum,
 * le compilateur refuse toute valeur qui n'existe pas.
 * Méthodes utiles : TypeSalle.values() (toutes les valeurs), TypeSalle.valueOf("TD"), t.name() -> "TD"
 */
public enum TypeSalle {
    AMPHI, TD, TP
}
