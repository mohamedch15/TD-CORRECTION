package fr.miage.td2.repository;

import fr.miage.td2.model.Salle;
import fr.miage.td2.model.StatutSalle;
import fr.miage.td2.model.TypeSalle;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

/*
 * REPOSITORY Spring Data JPA : une INTERFACE suffit, Spring écrit la classe au démarrage.
 * JpaRepository<Salle, Long> = <entité gérée, type de son @Id>
 *
 * CRUD OFFERT (rien à écrire) :
 *   save(s)        -> INSERT si id null, UPDATE sinon
 *   findAll()      -> List<Salle>
 *   findById(id)   -> Optional<Salle>
 *   deleteById(id) / delete(s) / count() / existsById(id)
 *
 * REQUÊTES PAR NOM DE MÉTHODE : Spring lit le nom et fabrique la requête.
 *   préfixe (find / count / exists / delete) + By + Attribut(s) + mots-clés
 * ⚠️ le mot après "By" doit être EXACTEMENT un attribut de l'entité, sinon l'appli ne démarre pas.
 */
public interface SalleRepository extends JpaRepository<Salle, Long> {

    List<Salle> findByType(TypeSalle type);                               // WHERE type = ?

    List<Salle> findByStatut(StatutSalle statut);                         // WHERE statut = ?

    List<Salle> findByNomContainingIgnoreCase(String morceau);            // WHERE LOWER(nom) LIKE '%morceau%'

    List<Salle> findByCapaciteGreaterThanEqual(int min);                  // WHERE capacite >= ?

    List<Salle> findByTypeAndStatut(TypeSalle type, StatutSalle statut);  // WHERE type = ? AND statut = ?

    List<Salle> findAllByOrderByCapaciteDesc();                           // ORDER BY capacite DESC

    long countByType(TypeSalle type);                                     // SELECT COUNT(*) ... WHERE type = ?

    /*
     * @Query : requête écrite à la main en JPQL (on parle des CLASSES et ATTRIBUTS Java, pas des tables).
     * Recherche multi-critères : chaque critère est ignoré s'il est NULL grâce à  (:x IS NULL OR ...)
     * @Param("x") relie le paramètre Java au :x de la requête.
     */
    @Query("SELECT s FROM Salle s WHERE (:type IS NULL OR s.type = :type) "
         + "AND (:statut IS NULL OR s.statut = :statut) "
         + "AND (:nom IS NULL OR LOWER(s.nom) LIKE LOWER(CONCAT('%', :nom, '%')))")
    List<Salle> rechercher(@Param("type") TypeSalle type,
                           @Param("statut") StatutSalle statut,
                           @Param("nom") String nom);
}
