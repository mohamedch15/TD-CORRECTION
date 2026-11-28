package fr.miage.td1.dao;

import fr.miage.td1.model.Membre;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;

import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/*
 * =====================================================================================
 *  VERSION "AVANT" : JDBC CLASSIQUE  (ce que l'on trouve dans le dépôt Git de l'examen)
 * =====================================================================================
 * Cette version est écrite CORRECTEMENT (try-with-resources, PreparedStatement, gestion des NULL)
 * pour montrer tout ce qu'il faut faire à la main. Les commentaires "⚠️ À L'EXAMEN" montrent
 * les ERREURS qu'on trouve souvent dans le code fourni, à signaler par un commentaire (question 1.1).
 *
 * Les 5 étapes du JDBC classique, toujours les mêmes :
 *   1. ouvrir une Connection         (DriverManager.getConnection)
 *   2. préparer la requête           (PreparedStatement + "?")
 *   3. remplir les "?"               (ps.setString(1, ...), ps.setLong(2, ...))
 *   4. exécuter                      (executeQuery -> ResultSet  /  executeUpdate -> int)
 *   5. lire le ResultSet ligne par ligne (while (rs.next())) puis FERMER tout
 *
 * @Repository("membreDaoJdbc") : bean nommé. Il n'est PAS utilisé par défaut, car l'autre
 * implémentation porte @Primary. Pour l'utiliser : @Qualifier("membreDaoJdbc") dans le service.
 */
@Repository("membreDaoJdbc")
public class MembreDaoJdbc implements MembreDao {

    // ⚠️ À L'EXAMEN : souvent écrit en dur -> private String url = "jdbc:h2:mem:..."; user = "sa" ...
    //    Problème : changer de base = modifier le code et recompiler.
    //    Ici on les lit dans application.properties avec @Value.
    @Value("${spring.datasource.url}")
    private String url;
    @Value("${spring.datasource.username}")
    private String user;
    @Value("${spring.datasource.password}")
    private String password;

    private static final String COLONNES =
            "id, nom, email, actif, date_inscription, derniere_visite, nb_retards";

    // ⚠️ À L'EXAMEN : une nouvelle connexion physique à CHAQUE appel = lent (pas de pool).
    //    JdbcTemplate utilise un pool (HikariCP) : les connexions sont réutilisées.
    private Connection connexion() throws SQLException {
        return DriverManager.getConnection(url, user, password);
    }

    /*
     * Le mapping "une ligne du ResultSet -> un objet Membre".
     * En JDBC classique on le met dans une méthode privée pour ne pas le recopier.
     * ⚠️ À L'EXAMEN : ce bloc est souvent COPIÉ-COLLÉ dans chaque méthode
     *    -> une colonne renommée = N endroits à corriger.
     */
    private Membre lireLigne(ResultSet rs) throws SQLException {
        Membre m = new Membre();
        m.setId(rs.getLong("id"));
        m.setNom(rs.getString("nom"));
        m.setEmail(rs.getString("email"));
        m.setActif(rs.getBoolean("actif"));

        // ⚠️ À L'EXAMEN : rs.getDate("date_inscription").toLocalDate()
        //    -> NullPointerException si la colonne est NULL. Il faut tester avant.
        Date d = rs.getDate("date_inscription");
        m.setDateInscription(d == null ? null : d.toLocalDate());

        Timestamp t = rs.getTimestamp("derniere_visite");
        m.setDerniereVisite(t == null ? null : t.toLocalDateTime());

        // ⚠️ À L'EXAMEN (piège n°1) : rs.getInt("nb_retards") renvoie 0 quand la colonne est NULL !
        //    "non renseigné" devient "0 retard" -> toute MOYENNE est fausse.
        //    Solution : getObject(..., Integer.class) qui renvoie bien null.
        m.setNbRetards(rs.getObject("nb_retards", Integer.class));
        return m;
    }

    @Override
    public List<Membre> findAll() {
        List<Membre> liste = new ArrayList<>();
        // try-with-resources : tout ce qui est déclaré dans les () est FERMÉ automatiquement,
        // même en cas d'exception.
        // ⚠️ À L'EXAMEN : Connection / Statement / ResultSet jamais fermés -> FUITE de connexions,
        //    la base finit par refuser les nouvelles connexions.
        try (Connection conn = connexion();
             PreparedStatement ps = conn.prepareStatement("SELECT " + COLONNES + " FROM membres");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {                 // rs.next() avance d'une ligne ; false quand c'est fini
                liste.add(lireLigne(rs));
            }
        } catch (SQLException e) {
            // ⚠️ À L'EXAMEN : catch (SQLException e) { e.printStackTrace(); }  puis "return liste;"
            //    -> erreur AVALÉE : l'appli renvoie une liste vide sans dire pourquoi.
            //    Mieux : relancer une exception non vérifiée.
            throw new RuntimeException("Erreur SQL dans findAll", e);
        }
        return liste;
    }

    @Override
    public Optional<Membre> findById(Long id) {
        try (Connection conn = connexion();
             PreparedStatement ps = conn.prepareStatement("SELECT " + COLONNES + " FROM membres WHERE id = ?")) {
            ps.setLong(1, id);                  // le 1er "?" (les index commencent à 1, pas à 0 !)
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(lireLigne(rs));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
        // ⚠️ À L'EXAMEN : "return null;" -> NullPointerException chez l'appelant. Optional est plus sûr.
        return Optional.empty();
    }

    @Override
    public List<Membre> findByNom(String nom) {
        // ⚠️ À L'EXAMEN (faille grave) : INJECTION SQL
        //    st.executeQuery("SELECT * FROM membres WHERE nom = '" + nom + "'");
        //    Si nom = "x' OR '1'='1"  -> la requête renvoie TOUS les membres.
        //    Solution : PreparedStatement avec "?" : la valeur est envoyée SÉPARÉMENT du SQL.
        List<Membre> liste = new ArrayList<>();
        try (Connection conn = connexion();
             PreparedStatement ps = conn.prepareStatement("SELECT " + COLONNES + " FROM membres WHERE nom = ?")) {
            ps.setString(1, nom);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    liste.add(lireLigne(rs));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
        return liste;
    }

    @Override
    public int save(Membre m) {
        String sql = "INSERT INTO membres (nom, email, actif, date_inscription, derniere_visite, nb_retards) "
                   + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = connexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            remplirParametres(ps, m);
            return ps.executeUpdate();          // nombre de lignes insérées (1)
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public int update(Membre m) {
        String sql = "UPDATE membres SET nom = ?, email = ?, actif = ?, date_inscription = ?, "
                   + "derniere_visite = ?, nb_retards = ? WHERE id = ?";
        try (Connection conn = connexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            remplirParametres(ps, m);
            ps.setLong(7, m.getId());           // 7e "?" = le WHERE id = ?
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    // Les 6 premiers "?" sont les mêmes pour INSERT et UPDATE
    private void remplirParametres(PreparedStatement ps, Membre m) throws SQLException {
        ps.setString(1, m.getNom());
        ps.setString(2, m.getEmail());
        ps.setBoolean(3, m.isActif());
        // ⚠️ À L'EXAMEN : ps.setDate(4, Date.valueOf(m.getDateInscription())) -> NPE si la date est null
        if (m.getDateInscription() == null) ps.setNull(4, Types.DATE);
        else ps.setDate(4, Date.valueOf(m.getDateInscription()));
        if (m.getDerniereVisite() == null) ps.setNull(5, Types.TIMESTAMP);
        else ps.setTimestamp(5, Timestamp.valueOf(m.getDerniereVisite()));
        // ⚠️ À L'EXAMEN : ps.setInt(6, m.getNbRetards()) -> NPE si null (déballage Integer -> int)
        if (m.getNbRetards() == null) ps.setNull(6, Types.INTEGER);
        else ps.setInt(6, m.getNbRetards());
    }

    @Override
    public int deleteById(Long id) {
        try (Connection conn = connexion();
             PreparedStatement ps = conn.prepareStatement("DELETE FROM membres WHERE id = ?")) {
            ps.setLong(1, id);
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public List<Membre> findActifsInscritsAvant(LocalDate dateLimite) {
        List<Membre> liste = new ArrayList<>();
        String sql = "SELECT " + COLONNES + " FROM membres WHERE actif = TRUE AND date_inscription < ? "
                   + "ORDER BY date_inscription ASC";
        try (Connection conn = connexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(dateLimite));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) liste.add(lireLigne(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
        return liste;
    }

    @Override
    public List<Membre> findActifsParDerniereVisiteDesc() {
        List<Membre> liste = new ArrayList<>();
        String sql = "SELECT " + COLONNES + " FROM membres WHERE actif = TRUE "
                   + "ORDER BY derniere_visite DESC NULLS LAST";
        try (Connection conn = connexion();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) liste.add(lireLigne(rs));
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
        return liste;
    }

    @Override
    public Double moyenneRetards() {
        try (Connection conn = connexion();
             PreparedStatement ps = conn.prepareStatement(
                     "SELECT AVG(CAST(nb_retards AS DOUBLE)) FROM membres");
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return rs.getObject(1, Double.class);     // colonne n°1 du résultat (peut être null)
            }
            return null;
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public int countActifs() {
        try (Connection conn = connexion();
             PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM membres WHERE actif = TRUE");
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }
}
