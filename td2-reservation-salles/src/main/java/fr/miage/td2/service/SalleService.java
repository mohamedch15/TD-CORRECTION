package fr.miage.td2.service;

import fr.miage.td2.model.Salle;
import fr.miage.td2.model.StatutSalle;
import fr.miage.td2.model.TypeSalle;
import fr.miage.td2.repository.ReservationRepository;
import fr.miage.td2.repository.SalleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/*
 * ⭐ COMMENTAIRE DEMANDÉ À L'EXAMEN : "intérêt de la couche service"
 * ---------------------------------------------------------------
 * Pourquoi un service au lieu d'appeler le repository directement depuis le contrôleur ?
 *  - il CENTRALISE la logique métier : chaque règle est écrite UNE fois et s'applique partout
 *    (pages Thymeleaf, API REST, tests) ;
 *  - SÉPARATION DES RESPONSABILITÉS : contrôleur = web (URL, paramètres, vue),
 *    service = règles métier, repository = accès aux données ;
 *  - les règles se TESTENT sans lancer de serveur web ;
 *  - il gère les TRANSACTIONS (@Transactional) : plusieurs opérations en "tout ou rien".
 *
 * @Service : Spring crée UN objet (un "bean") de cette classe et l'injecte là où on en a besoin.
 */
@Service
public class SalleService {

    private final SalleRepository salleRepository;
    private final ReservationRepository reservationRepository;

    /*
     * INJECTION DE DÉPENDANCES par constructeur.
     * On n'écrit JAMAIS "new SalleRepository()" : c'est Spring qui fournit les objets
     * (= INVERSION DE CONTRÔLE : ce n'est plus nous qui créons, c'est le conteneur Spring).
     * Avec un seul constructeur, @Autowired est inutile.
     */
    public SalleService(SalleRepository salleRepository, ReservationRepository reservationRepository) {
        this.salleRepository = salleRepository;
        this.reservationRepository = reservationRepository;
    }

    // ====================== CRUD ======================

    public List<Salle> listerToutes() {
        return salleRepository.findAll();
    }

    public Salle trouver(Long id) {
        // findById renvoie un Optional (une "boîte" qui peut être vide)
        // orElseThrow : si vide -> exception avec un message clair (au lieu d'un null)
        return salleRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Salle introuvable : " + id));
    }

    public Salle enregistrer(Salle salle) {
        if (salle.getCapacite() <= 0) {
            throw new IllegalArgumentException("La capacité doit être positive");
        }
        return salleRepository.save(salle);          // id null -> INSERT ; id rempli -> UPDATE
    }

    /*
     * @Transactional : les deux suppressions réussissent ENSEMBLE ou aucune (si erreur -> rollback).
     * Obligatoire aussi pour les méthodes "deleteBy..." dérivées de Spring Data.
     * On supprime d'abord les réservations pour ne pas garder de réservations "orphelines".
     */
    @Transactional
    public void supprimer(Long id) {
        reservationRepository.deleteBySalleId(id);
        salleRepository.deleteById(id);
    }

    // ====================== MOYENNE GROUPÉE ======================
    // "Nombre moyen de réservations PAR SALLE, groupé PAR TYPE"
    // = pour chaque type : total des réservations de ses salles / nombre de salles

    // Version 1 : boucle (la plus facile à expliquer)
    public Map<TypeSalle, Double> moyenneReservationsParType() {
        Map<TypeSalle, Double> moyennes = new EnumMap<>(TypeSalle.class);   // Map triée dans l'ordre de l'enum
        for (TypeSalle type : TypeSalle.values()) {
            List<Salle> salles = salleRepository.findByType(type);
            if (salles.isEmpty()) {
                continue;                          // pas de salle -> pas de moyenne (évite la division par 0)
            }
            long total = 0;
            for (Salle s : salles) {
                total += reservationRepository.countBySalleId(s.getId());
            }
            // ⚠️ (double) obligatoire : sans lui, 1 / 2 = 0 (division entière)
            moyennes.put(type, (double) total / salles.size());
        }
        return moyennes;                           // {AMPHI=2.0, TD=0.5, TP=0.0}
    }

    // Version 2 : streams (même résultat)
    //   groupingBy(clé, collecteur) : regroupe les salles par type
    //   averagingDouble(f)          : fait la moyenne de f(salle) dans chaque groupe
    public Map<TypeSalle, Double> moyenneReservationsParTypeStreams() {
        return salleRepository.findAll().stream()
                .collect(Collectors.groupingBy(
                        Salle::getType,
                        Collectors.averagingDouble(s -> reservationRepository.countBySalleId(s.getId()))));
    }

    // Autre exemple de groupement : nombre de salles par statut -> {DISPONIBLE=2, FERMEE=1, TRAVAUX=1}
    public Map<StatutSalle, Long> nombreSallesParStatut() {
        return salleRepository.findAll().stream()
                .collect(Collectors.groupingBy(Salle::getStatut, Collectors.counting()));
    }

    // ====================== RECHERCHE MULTI-CRITÈRES ======================
    /*
     * Chaque critère est OPTIONNEL (null ou vide = "pas de filtre").
     * L'astuce :  critere == null || condition
     *   - critère vide  -> l'expression vaut true -> la salle passe
     *   - sinon         -> on garde seulement les salles qui respectent la condition
     */
    public List<Salle> rechercher(TypeSalle type, StatutSalle statut, String nom) {
        String nomFiltre = (nom == null || nom.isBlank()) ? null : nom.trim().toLowerCase();   // "" -> null

        return salleRepository.findAll().stream()
                .filter(s -> type == null || s.getType() == type)
                .filter(s -> statut == null || s.getStatut() == statut)
                .filter(s -> nomFiltre == null
                        || (s.getNom() != null && s.getNom().toLowerCase().contains(nomFiltre)))   // recherche PARTIELLE
                .toList();
    }

    // Même recherche, faite par la base (repository @Query)
    public List<Salle> rechercherEnBase(TypeSalle type, StatutSalle statut, String nom) {
        String nomFiltre = (nom == null || nom.isBlank()) ? null : nom.trim();
        return salleRepository.rechercher(type, statut, nomFiltre);
    }
}
