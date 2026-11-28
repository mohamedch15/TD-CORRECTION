package fr.miage.td1.dao;

import fr.miage.td1.model.Membre;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/*
 * Le DAO (Data Access Object) = la SEULE couche qui écrit du SQL.
 * On le déclare en INTERFACE pour avoir DEUX implémentations comparables :
 *   - MembreDaoJdbc          : JDBC classique   (le code "AVANT" de l'examen)
 *   - MembreDaoJdbcTemplate  : JdbcTemplate     (le code "APRÈS", marqué @Primary)
 * Le service dépend de l'interface : on change d'implémentation sans toucher au service.
 */
public interface MembreDao {

    // ----- CRUD -----
    List<Membre> findAll();
    Optional<Membre> findById(Long id);
    List<Membre> findByNom(String nom);
    int save(Membre membre);
    int update(Membre membre);
    int deleteById(Long id);

    // ----- Requêtes "métier" faites directement en SQL -----
    List<Membre> findActifsInscritsAvant(LocalDate dateLimite);   // fidèles
    List<Membre> findActifsParDerniereVisiteDesc();                // tri
    Double moyenneRetards();                                       // AVG (ignore NULL)
    int countActifs();                                             // COUNT
}
