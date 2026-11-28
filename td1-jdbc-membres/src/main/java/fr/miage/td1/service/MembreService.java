package fr.miage.td1.service;

import fr.miage.td1.dao.MembreDao;
import fr.miage.td1.model.Membre;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

/*
 * COUCHE SERVICE = la logique métier (filtres, tris, calculs, règles).
 * Intérêt : le contrôleur reste simple (il ne fait que du web), le DAO ne fait que du SQL,
 * et chaque règle est écrite UNE seule fois.
 *
 * Pour chaque fonctionnalité, DEUX façons sont montrées :
 *   (A) en Java avec les streams, à partir de dao.findAll()   -> simple, marche partout
 *   (B) en SQL, via une méthode du DAO                        -> la base fait le travail
 * À l'examen, UNE des deux suffit (la version streams est la plus rapide à écrire).
 */
@Service
public class MembreService {

    private final MembreDao membreDao;

    /*
     * @Value("${cle}") : Spring lit la valeur dans application.properties et la met dans l'attribut.
     * Spring convertit tout seul le texte "365" en long.
     * ⚠️ Marche seulement dans une classe gérée par Spring (@Service, @Repository, @Controller...).
     *    Sur un objet créé avec "new MembreService(...)", l'attribut vaut 0.
     * ⚠️ Clé absente ou mal écrite -> erreur au démarrage "Could not resolve placeholder".
     *    Valeur par défaut possible : @Value("${membre.fidelite.min:365}")
     */
    @Value("${membre.fidelite.min}")
    private long fideliteMinJours;

    @Value("${membre.retards.max}")
    private int retardsMax;

    /*
     * Injection par CONSTRUCTEUR : Spring appelle ce constructeur et fournit le MembreDao.
     * Deux implémentations existent -> Spring prend celle marquée @Primary (JdbcTemplate).
     * Pour forcer la version JDBC classique :
     *   public MembreService(@Qualifier("membreDaoJdbc") MembreDao membreDao) { ... }
     */
    public MembreService(MembreDao membreDao) {
        this.membreDao = membreDao;
    }

    // ===================== CRUD (simple délégation au DAO) =====================

    public List<Membre> listerTous() {
        return membreDao.findAll();
    }

    public Membre trouver(Long id) {
        // orElseThrow : si l'Optional est vide, on lance l'exception -> pas de null qui traîne
        return membreDao.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Membre introuvable : " + id));
    }

    public void ajouter(Membre m) {
        if (m.getNom() == null || m.getNom().isBlank()) {               // une règle métier simple
            throw new IllegalArgumentException("Le nom est obligatoire");
        }
        membreDao.save(m);
    }

    public void modifier(Long id, Membre m) {
        trouver(id);                                                     // vérifie qu'il existe
        m.setId(id);
        membreDao.update(m);
    }

    public void supprimer(Long id) {
        membreDao.deleteById(id);
    }

    // ===================== Q2 : FILTRER avec une valeur @Value =====================
    // "Lister les membres ACTIFS dont l'ancienneté DÉPASSE membre.fidelite.min"

    // (A) Version streams
    public List<Membre> membresFideles() {
        return membreDao.findAll().stream()
                .filter(Membre::isActif)                                  // tamis 1 : actif
                .filter(m -> m.getAncienneteJours() > fideliteMinJours)   // tamis 2 : "dépasse" = >
                .toList();
    }

    // (B) Version SQL : "ancienneté > N jours"  <=>  "inscrit AVANT aujourd'hui - N jours"
    public List<Membre> membresFidelesSql() {
        LocalDate dateLimite = LocalDate.now().minusDays(fideliteMinJours);
        return membreDao.findActifsInscritsAvant(dateLimite);
    }

    // ===================== Q3 : TRIER =====================

    // Fidèles triés par ancienneté DÉCROISSANTE (le plus ancien d'abord)
    public List<Membre> membresFidelesTries() {
        return membresFideles().stream()
                // comparingLong(...) trie du plus petit au plus grand ; reversed() inverse -> décroissant
                .sorted(Comparator.comparingLong(Membre::getAncienneteJours).reversed())
                .toList();
    }

    // Actifs triés par dernière visite DÉCROISSANTE (les "jamais venus" = null à la fin)
    public List<Membre> actifsParDerniereVisite() {
        return membreDao.findAll().stream()
                .filter(Membre::isActif)
                // ⭐ nullsLast obligatoire : comparer une date avec null -> NullPointerException
                .sorted(Comparator.comparing(Membre::getDerniereVisite,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
    }

    // Variante : tri sur DEUX critères (actifs d'abord, puis par nom A->Z)
    public List<Membre> triMultiCriteres() {
        return membreDao.findAll().stream()
                .sorted(Comparator.comparing(Membre::isActif).reversed()  // true avant false
                        .thenComparing(Membre::getNom))
                .toList();
    }

    // ===================== Q4 : MOYENNE en ignorant les NULL =====================

    // (A) Version streams
    public double moyenneRetards() {
        return membreDao.findAll().stream()
                .map(Membre::getNbRetards)        // Stream<Integer> : 2, null, 5, 0, 4
                .filter(Objects::nonNull)         // ⭐ on IGNORE les non renseignés : 2, 5, 0, 4  (0 est GARDÉ)
                .mapToInt(Integer::intValue)      // IntStream -> donne accès à average(), sum(), max()...
                .average()                        // OptionalDouble (vide s'il n'y a aucun élément)
                .orElse(0.0);                     // valeur si vide (évite la division par 0)
        // Résultat avec data.sql : 11 / 4 = 2.75
    }

    // (B) Version SQL : AVG ignore les NULL tout seul
    public double moyenneRetardsSql() {
        Double moyenne = membreDao.moyenneRetards();
        return moyenne == null ? 0.0 : moyenne;   // AVG renvoie NULL si aucune valeur
    }

    // ===================== Autres calculs utiles (streams) =====================

    // Compter
    public long nombreActifs() {
        return membreDao.findAll().stream().filter(Membre::isActif).count();
    }

    // Somme / max (en ignorant null)
    public int totalRetards() {
        return membreDao.findAll().stream()
                .map(Membre::getNbRetards).filter(Objects::nonNull)
                .mapToInt(Integer::intValue).sum();
    }

    // Membres à surveiller : nombre de retards > membre.retards.max
    public List<Membre> membresARelancer() {
        return membreDao.findAll().stream()
                .filter(m -> m.getNbRetards() != null && m.getNbRetards() > retardsMax)
                .toList();
    }

    // GROUPER : moyenne des retards selon actif / inactif  -> {true=2.0, false=5.0}
    public Map<Boolean, Double> moyenneRetardsParStatut() {
        return membreDao.findAll().stream()
                .filter(m -> m.getNbRetards() != null)
                .collect(Collectors.groupingBy(Membre::isActif,
                        Collectors.averagingInt(Membre::getNbRetards)));
    }

    // Statistiques complètes en une fois (count, sum, min, max, average)
    public IntSummaryStatistics statistiquesRetards() {
        return membreDao.findAll().stream()
                .map(Membre::getNbRetards).filter(Objects::nonNull)
                .mapToInt(Integer::intValue)
                .summaryStatistics();
    }
}
