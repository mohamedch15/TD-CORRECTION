package fr.miage.td1.dao;

import fr.miage.td1.model.Membre;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/*
 * =====================================================================================
 *  VERSION "APRÈS" : JdbcTemplate   (question "simplifiez avec JdbcTemplate")
 * =====================================================================================
 * JdbcTemplate fait À NOTRE PLACE :
 *   ✅ ouvrir / fermer la connexion (pool HikariCP)   ✅ la boucle while (rs.next())
 *   ✅ fermer PreparedStatement et ResultSet           ✅ convertir SQLException en exception Spring
 *   ✅ remplir les "?" dans l'ordre                    ✅ gérer les null en paramètre
 * Il nous reste : écrire le SQL + dire UNE FOIS comment lire une ligne (RowMapper).
 *
 * Les 3 méthodes à connaître :
 *   query(sql, rowMapper, params...)            -> List<T>      (SELECT plusieurs lignes)
 *   queryForObject(sql, Type.class, params...)  -> T            (SELECT UNE valeur : COUNT, AVG, MAX...)
 *   queryForObject(sql, rowMapper, params...)   -> T            (SELECT exactement UNE ligne, sinon exception)
 *   update(sql, params...)                      -> int          (INSERT / UPDATE / DELETE : nb de lignes)
 *
 * @Primary : quand Spring doit injecter un MembreDao et en trouve DEUX, il prend celui-ci.
 * (Sans @Primary : erreur au démarrage "expected single matching bean but found 2".)
 */
@Primary
@Repository
public class MembreDaoJdbcTemplate implements MembreDao {

    private static final String COLONNES =
            "id, nom, email, actif, date_inscription, derniere_visite, nb_retards";

    private final JdbcTemplate jdbcTemplate;

    // Injection par constructeur : Spring a créé le JdbcTemplate grâce à spring.datasource.*
    public MembreDaoJdbcTemplate(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /*
     * RowMapper = "comment transformer UNE ligne en UN objet". C'est une lambda :
     *   (rs, numLigne) -> { ... return objet; }
     *   rs       : la ligne courante (Spring a déjà fait rs.next())
     *   numLigne : numéro de la ligne (0, 1, 2...), rarement utilisé
     * JdbcTemplate l'appelle pour CHAQUE ligne et remplit la List tout seul.
     */
    private final RowMapper<Membre> mapper = (rs, numLigne) -> {
        Membre m = new Membre();
        m.setId(rs.getLong("id"));
        m.setNom(rs.getString("nom"));
        m.setEmail(rs.getString("email"));
        m.setActif(rs.getBoolean("actif"));
        // getObject(colonne, Classe) : convertit directement en LocalDate / LocalDateTime,
        // et renvoie null si la colonne est NULL (pas de NullPointerException)
        m.setDateInscription(rs.getObject("date_inscription", LocalDate.class));
        m.setDerniereVisite(rs.getObject("derniere_visite", LocalDateTime.class));
        // ⭐ getObject(..., Integer.class) garde le NULL (getInt le changerait en 0)
        m.setNbRetards(rs.getObject("nb_retards", Integer.class));
        return m;
    };

    // ---------------- CRUD ----------------

    @Override
    public List<Membre> findAll() {
        return jdbcTemplate.query("SELECT " + COLONNES + " FROM membres", mapper);
    }

    @Override
    public Optional<Membre> findById(Long id) {
        // On évite queryForObject(sql, mapper, id) : il lance EmptyResultDataAccessException si 0 ligne.
        // query(...) renvoie une liste (vide ou avec 1 élément) -> findFirst() -> Optional.
        return jdbcTemplate.query("SELECT " + COLONNES + " FROM membres WHERE id = ?", mapper, id)
                .stream()
                .findFirst();
    }

    @Override
    public List<Membre> findByNom(String nom) {
        // Les valeurs après le mapper remplacent les "?" DANS L'ORDRE -> pas d'injection SQL
        return jdbcTemplate.query("SELECT " + COLONNES + " FROM membres WHERE nom = ?", mapper, nom);
    }

    @Override
    public int save(Membre m) {
        return jdbcTemplate.update(
                "INSERT INTO membres (nom, email, actif, date_inscription, derniere_visite, nb_retards) "
              + "VALUES (?, ?, ?, ?, ?, ?)",
                m.getNom(), m.getEmail(), m.isActif(),
                m.getDateInscription(), m.getDerniereVisite(), m.getNbRetards());   // null accepté
    }

    @Override
    public int update(Membre m) {
        return jdbcTemplate.update(
                "UPDATE membres SET nom = ?, email = ?, actif = ?, date_inscription = ?, "
              + "derniere_visite = ?, nb_retards = ? WHERE id = ?",
                m.getNom(), m.getEmail(), m.isActif(),
                m.getDateInscription(), m.getDerniereVisite(), m.getNbRetards(),
                m.getId());                                                         // 7e "?"
    }

    @Override
    public int deleteById(Long id) {
        return jdbcTemplate.update("DELETE FROM membres WHERE id = ?", id);
    }

    // ---------------- Requêtes métier en SQL ----------------

    // Fidèles : actifs ET inscrits avant (aujourd'hui - N jours). Triés par ancienneté DÉCROISSANTE
    // ⚠️ ancienneté décroissante = date d'inscription CROISSANTE (ASC) : le plus ancien a la plus petite date
    @Override
    public List<Membre> findActifsInscritsAvant(LocalDate dateLimite) {
        return jdbcTemplate.query(
                "SELECT " + COLONNES + " FROM membres WHERE actif = TRUE AND date_inscription < ? "
              + "ORDER BY date_inscription ASC",
                mapper, dateLimite);
    }

    // Tri par dernière visite DÉCROISSANTE ; NULLS LAST = les "jamais venus" à la fin
    @Override
    public List<Membre> findActifsParDerniereVisiteDesc() {
        return jdbcTemplate.query(
                "SELECT " + COLONNES + " FROM membres WHERE actif = TRUE "
              + "ORDER BY derniere_visite DESC NULLS LAST",
                mapper);
    }

    // AVG ignore AUTOMATIQUEMENT les NULL. CAST(... AS DOUBLE) : sinon H2 peut faire une moyenne entière.
    // Renvoie null s'il n'y a aucune valeur renseignée.
    @Override
    public Double moyenneRetards() {
        return jdbcTemplate.queryForObject(
                "SELECT AVG(CAST(nb_retards AS DOUBLE)) FROM membres", Double.class);
    }

    // Une seule valeur -> queryForObject(sql, Integer.class). Pas besoin de RowMapper.
    @Override
    public int countActifs() {
        Integer nb = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM membres WHERE actif = TRUE", Integer.class);
        return nb == null ? 0 : nb;
    }
}
