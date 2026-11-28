# 📘 Aide-mémoire : Développement web en Java (Spring Boot)

**CHOUADRA Mohammed – M2 MIAGE**, documentation pour l'examen (exercice 1 + exercice 2)

> Le **code complet et commenté** est dans [`td1-jdbc-membres/`](td1-jdbc-membres) (exercice 1) et [`td2-reservation-salles/`](td2-reservation-salles) (exercice 2).
> Cherche ici la notion, puis copie le modèle dans le bon fichier.

---

## Sommaire

**Partie A : bases (les deux exercices)**
1. [Créer et lancer un projet](#1-créer-et-lancer-un-projet)
2. [`application.properties` et `@Value`](#2-applicationproperties-et-value)
3. [Les couches et l'injection de dépendances](#3-les-couches-et-linjection-de-dépendances)
4. [Les streams (filtrer, trier, moyenne, grouper)](#4-les-streams-filtrer-trier-moyenne-grouper)
5. [Les dates (`LocalDate`, `ChronoUnit`)](#5-les-dates)

**Partie B : exercice 1 (JDBC → JdbcTemplate)**

6. [Git : cloner le projet](#6-git--cloner-le-projet)
7. [JDBC classique + les problèmes à commenter](#7-jdbc-classique--les-problèmes-à-commenter)
8. [JdbcTemplate](#8-jdbctemplate)
9. [Contrôleur REST](#9-contrôleur-rest)

**Partie C : exercice 2 (application web complète)**

10. [Jetty à la place de Tomcat](#10-jetty-à-la-place-de-tomcat)
11. [Enums](#11-enums)
12. [Entités JPA](#12-entités-jpa)
13. [Repositories Spring Data](#13-repositories-spring-data)
14. [Service : règles métier](#14-service--règles-métier)
15. [Contrôleur MVC](#15-contrôleur-mvc)
16. [Thymeleaf](#16-thymeleaf)
17. [Recherche multi-critères](#17-recherche-multi-critères)
18. [HttpSession](#18-httpsession)
19. [Bonus `th:class` (rouge)](#19-bonus-thclass)
20. [data.sql et console H2](#20-datasql-et-console-h2)

**Partie D**

21. [⚠️ Erreurs fréquentes et solutions](#21-️-erreurs-fréquentes-et-solutions)
22. [✅ Checklist le jour de l'examen](#22--checklist-le-jour-de-lexamen)

---

# PARTIE A : BASES

## 1. Créer et lancer un projet

**https://start.spring.io**
- Project **Maven**, Language **Java**, Java **21**.
- Group `fr.miage`, Artifact `nom-du-projet`.
- **Package name** : à corriger, car les tirets sont interdits (`fr.miage.nomcourt`).
- Dependencies :
  - exercice 2 : **Spring Web, Thymeleaf, Spring Data JPA, H2 Database** ;
  - exercice 1 : **Spring Web, JDBC API, H2**.

**Ouvrir dans IntelliJ :** File > Open → choisir **`pom.xml`** → **Open as Project**. Le JDK doit être en 21 (File > Project Structure > SDK).

**Lancer :**
- bouton ▶ sur la classe `...Application` ;
- ou dans le terminal : `.\mvnw.cmd spring-boot:run` (Windows) / `./mvnw spring-boot:run`.

**Erreur « No compiler is provided » / mauvais JDK (PowerShell) :**
```powershell
$env:JAVA_HOME="C:\Users\meryem\.jdks\temurin-21.0.13.1"
$env:Path="$env:JAVA_HOME\bin;$env:Path"
```

**La règle des packages :** toutes les classes doivent être **dans le package de `...Application` ou en dessous**. Sinon Spring ne les trouve pas (404, bean introuvable).
```
fr/miage/td2/
├── Td2Application.java       ← @SpringBootApplication
├── model/        (entités, enums)
├── repository/   (accès aux données)
├── service/      (règles métier)
└── controller/   (web)
```

**Une classe publique = un fichier du même nom** (`SalleRepository` dans `SalleRepository.java`).

---

## 2. `application.properties` et `@Value`

```properties
spring.datasource.url=jdbc:h2:mem:mabase     # nom fixe de la base
spring.h2.console.enabled=true               # http://localhost:8080/h2-console
spring.jpa.show-sql=true                     # affiche le SQL d'Hibernate
spring.jpa.defer-datasource-initialization=true   # JPA : data.sql APRÈS la création des tables
server.port=8081                             # changer de port si 8080 est pris

# valeurs métier inventées par l'énoncé
membre.fidelite.min=365
acces.admin.max=2
```

**Lire une valeur dans le code :**
```java
@Value("${membre.fidelite.min}")
private long fideliteMin;                  // Spring convertit "365" en long

@Value("${membre.fidelite.min:365}")       // avec valeur par défaut si la clé est absente
private long fideliteMin;
```

| Piège | Conséquence |
|---|---|
| clé mal écrite ou absente | `Could not resolve placeholder` au démarrage |
| classe créée avec `new` | `@Value` ignoré → 0 / null |
| `@Value` dans une classe **sans** `@Service` / `@Controller` / `@Repository` | ignoré |

**Pourquoi `@Value` ?** On change la règle (365 → 730 jours) **sans toucher au code ni recompiler**.

---

## 3. Les couches et l'injection de dépendances

```
Navigateur → @Controller → @Service → @Repository → base de données
               (web)       (règles)    (SQL / JPA)
```

| Annotation | Couche | Rôle |
|---|---|---|
| `@Controller` | web | renvoie le **nom d'une page** Thymeleaf |
| `@RestController` | web | renvoie des **données** (JSON) |
| `@Service` | métier | règles, calculs, filtres |
| `@Repository` | données | SQL / JPA |
| `@SpringBootApplication` | démarrage | scan + configuration automatique |

**Bean** = objet créé et géré par Spring (un seul par classe, par défaut).

**Injection par constructeur** (la bonne méthode) :
```java
@Service
public class SalleService {
    private final SalleRepository salleRepository;

    public SalleService(SalleRepository salleRepository) {   // Spring fournit l'objet
        this.salleRepository = salleRepository;
    }
}
```
- **Inversion de contrôle (IoC)** : ce n'est pas nous qui faisons `new`, c'est Spring.
- Un seul constructeur → `@Autowired` est inutile.

**Deux implémentations de la même interface** → Spring ne sait pas laquelle choisir. Deux solutions :
```java
@Primary @Repository
public class MembreDaoJdbcTemplate implements MembreDao { }    // choisie par défaut

public MembreService(@Qualifier("membreDaoJdbc") MembreDao dao) { }   // choisir explicitement
```

**Commentaire « intérêt de la couche service »** (souvent demandé, à recopier) :
```java
/*
 * Intérêt de la couche service :
 *  - centralise la logique métier : chaque règle écrite une seule fois, appliquée partout ;
 *  - séparation des responsabilités : contrôleur = web, service = métier, repository = données ;
 *  - règles testables sans serveur web ;
 *  - gestion des transactions (@Transactional) : plusieurs opérations en "tout ou rien".
 */
```

---

## 4. Les streams (filtrer, trier, moyenne, grouper)

**Le principe :** `liste.stream()` → des opérations à la chaîne → un résultat.

### Filtrer
```java
liste.stream()
     .filter(Membre::isActif)                       // = .filter(m -> m.isActif())
     .filter(m -> m.getAncienneteJours() > min)     // "dépasse" = >    "au moins" = >=
     .toList();
```

### Trier
```java
.sorted(Comparator.comparing(Membre::getNom))                         // A → Z
.sorted(Comparator.comparing(Membre::getNom).reversed())              // Z → A
.sorted(Comparator.comparingLong(Membre::getAncienneteJours).reversed())   // décroissant (long)
.sorted(Comparator.comparingInt(Salle::getCapacite))                  // croissant (int)

// ⭐ Avec des valeurs NULL possibles (dates) : sinon NullPointerException
.sorted(Comparator.comparing(Membre::getDerniereVisite,
        Comparator.nullsLast(Comparator.reverseOrder())))             // décroissant, null à la fin

// Deux critères
.sorted(Comparator.comparing(Salle::getType).thenComparing(Salle::getNom))
```

### Moyenne, somme, compter, en ignorant les NULL
```java
double moyenne = liste.stream()
        .map(Membre::getNbRetards)          // Stream<Integer> : 2, null, 5, 0
        .filter(Objects::nonNull)           // ⭐ ignore les non renseignés (0 est GARDÉ)
        .mapToInt(Integer::intValue)        // IntStream → average(), sum(), max(), min()
        .average()                          // OptionalDouble
        .orElse(0.0);                       // si vide

long nb = liste.stream().filter(Membre::isActif).count();
int somme = ...mapToInt(Integer::intValue).sum();
IntSummaryStatistics st = ...mapToInt(...).summaryStatistics();   // count, sum, min, max, average
```

> **« Ignorer les non renseignés » ≠ « compter comme 0 »**
> Valeurs 2, NULL, 4, 0 → bonne moyenne : (2+4+0)/**3** = 2,0 ; fausse : (2+0+4+0)/**4** = 1,5.

### Grouper (`groupingBy`)
```java
// nombre par groupe
Map<StatutSalle, Long> nb = salles.stream()
        .collect(Collectors.groupingBy(Salle::getStatut, Collectors.counting()));

// moyenne par groupe
Map<TypeSalle, Double> moy = salles.stream()
        .collect(Collectors.groupingBy(Salle::getType,
                 Collectors.averagingDouble(s -> repo.countBySalleId(s.getId()))));

// liste par groupe
Map<TypeSalle, List<Salle>> parType = salles.stream()
        .collect(Collectors.groupingBy(Salle::getType));

// dictionnaire id → nom
Map<Long, String> noms = salles.stream()
        .collect(Collectors.toMap(Salle::getId, Salle::getNom));
```

### Moyenne groupée avec une boucle (plus facile à expliquer)
```java
Map<TypeSalle, Double> moyennes = new EnumMap<>(TypeSalle.class);
for (TypeSalle type : TypeSalle.values()) {
    List<Salle> salles = salleRepository.findByType(type);
    if (salles.isEmpty()) continue;                      // évite la division par 0
    long total = 0;
    for (Salle s : salles) total += reservationRepository.countBySalleId(s.getId());
    moyennes.put(type, (double) total / salles.size());  // ⚠️ (double) sinon division entière
}
```

### `Optional`
```java
repo.findById(id)                                   // Optional<Salle> (boîte peut-être vide)
    .orElseThrow(() -> new IllegalArgumentException("Introuvable : " + id));
optional.isPresent()   optional.orElse(valeurParDefaut)   optional.get()
```

---

## 5. Les dates

```java
LocalDate.now()                                   // aujourd'hui
LocalDate.now().minusDays(90)                     // il y a 90 jours  (plusDays, minusMonths, minusYears)
ChronoUnit.DAYS.between(date1, date2)             // nb de jours (YEARS, MONTHS)
date1.isBefore(date2)   date1.isAfter(date2)      // comparer
LocalDate.parse("2026-11-28")
```

| Java | SQL |
|---|---|
| `LocalDate` | `DATE` |
| `LocalDateTime` | `TIMESTAMP` |

**Astuce :** « ancienneté > N jours » ⟺ « date < aujourd'hui − N jours » (pour le faire en SQL).

**Valeur calculée** (pas de colonne), utilisable dans Thymeleaf (`${m.ancienneteJours}`) :
```java
public long getAncienneteJours() {
    if (dateInscription == null) return 0;
    return ChronoUnit.DAYS.between(dateInscription, LocalDate.now());
}
```

**Formulaire :** `@DateTimeFormat(iso = DateTimeFormat.ISO.DATE)` sur l'attribut + `<input type="date" th:field="*{date}">`.

---

# PARTIE B : EXERCICE 1 (JDBC → JdbcTemplate)

## 6. Git : cloner le projet

```bash
git clone https://gitlab.com/.../exercice1.git
cd exercice1
git status            # fichiers modifiés
git log --oneline     # historique
git add .  ;  git commit -m "message"  ;  git push
```
Puis dans IntelliJ : **Open** → `pom.xml` → **Open as Project**.

**Comprendre le projet, dans l'ordre :**
1. `pom.xml`
2. `application.properties`
3. `schema.sql` / `data.sql`
4. le modèle
5. le DAO
6. le service
7. le contrôleur

---

## 7. JDBC classique + les problèmes à commenter

📁 Code complet : [`td1-jdbc-membres/.../dao/MembreDaoJdbc.java`](td1-jdbc-membres/src/main/java/fr/miage/td1/dao/MembreDaoJdbc.java)

**Les 5 étapes :**
```java
try (Connection conn = DriverManager.getConnection(url, user, pwd);           // 1. connexion
     PreparedStatement ps = conn.prepareStatement(
             "SELECT id, nom FROM membres WHERE nom = ?")) {                   // 2. requête avec ?
    ps.setString(1, nom);                                                      // 3. remplir (index à partir de 1 !)
    try (ResultSet rs = ps.executeQuery()) {                                   // 4. exécuter
        while (rs.next()) {                                                    // 5. lire ligne par ligne
            Membre m = new Membre();
            m.setId(rs.getLong("id"));
            m.setNom(rs.getString("nom"));
            liste.add(m);
        }
    }
} catch (SQLException e) {
    throw new RuntimeException(e);
}
```
- `executeQuery()` → `ResultSet` (SELECT) ;
- `executeUpdate()` → `int` = nombre de lignes modifiées (INSERT / UPDATE / DELETE).

### ⭐ Les problèmes à repérer (question « ajoutez des commentaires »)

| Ce que tu vois dans le code | Commentaire à écrire |
|---|---|
| `Connection` / `Statement` / `ResultSet` sans `close()` ni try-with-resources | `// ⚠️ ressources jamais fermées : fuite de connexions` |
| `"... WHERE nom = '" + nom + "'"` | `// ⚠️ injection SQL : utiliser PreparedStatement avec ?` |
| `catch (SQLException e) { e.printStackTrace(); }` | `// ⚠️ erreur avalée : l'appelant reçoit une liste vide sans savoir pourquoi` |
| `String url = "jdbc:..."; user = "sa"` en dur | `// ⚠️ identifiants en dur : à mettre dans application.properties` |
| `DriverManager.getConnection` à chaque méthode | `// ⚠️ nouvelle connexion à chaque appel (lent, pas de pool)` |
| `rs.getInt("col")` sur une colonne qui peut être NULL | `// ⚠️ getInt renvoie 0 pour NULL : fausse les moyennes → getObject(col, Integer.class)` |
| `rs.getDate("d").toLocalDate()` | `// ⚠️ NullPointerException si la date est NULL` |
| `ps.setInt(6, m.getNbRetards())` avec un `Integer` null | `// ⚠️ NullPointerException (déballage) → setNull` |
| mapping `ResultSet → objet` copié dans chaque méthode | `// ⚠️ code dupliqué : une colonne renommée = N corrections` |
| `return null;` si non trouvé | `// ⚠️ risque de NullPointerException → Optional` |
| `SELECT *` | `// ⚠️ fragile si les colonnes changent` |
| `int` pour une valeur facultative | `// ⚠️ int ne peut pas être null → Integer` |

**Règle :** commenter = **signaler en une ligne**, pas tout réécrire (la réécriture vient avec JdbcTemplate).

---

## 8. JdbcTemplate

📁 Code complet : [`td1-jdbc-membres/.../dao/MembreDaoJdbcTemplate.java`](td1-jdbc-membres/src/main/java/fr/miage/td1/dao/MembreDaoJdbcTemplate.java)

**Dépendance** (si absente) :
```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-jdbc</artifactId>
</dependency>
```
Avec `spring.datasource.url/username/password`, Spring crée **seul** le `JdbcTemplate`.

### Le squelette à recopier
```java
@Repository
public class MembreDao {

    private final JdbcTemplate jdbcTemplate;

    public MembreDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    // Ligne → objet, écrit UNE fois
    private final RowMapper<Membre> mapper = (rs, numLigne) -> {
        Membre m = new Membre();
        m.setId(rs.getLong("id"));
        m.setNom(rs.getString("nom"));
        m.setActif(rs.getBoolean("actif"));
        m.setDateInscription(rs.getObject("date_inscription", LocalDate.class));   // null OK
        m.setNbRetards(rs.getObject("nb_retards", Integer.class));                // NULL reste null
        return m;
    };

    public List<Membre> findAll() {
        return jdbcTemplate.query("SELECT id, nom, actif, date_inscription, nb_retards FROM membres", mapper);
    }

    public Optional<Membre> findById(Long id) {
        return jdbcTemplate.query("SELECT ... FROM membres WHERE id = ?", mapper, id)
                .stream().findFirst();
    }

    public int save(Membre m) {
        return jdbcTemplate.update("INSERT INTO membres (nom, actif, date_inscription, nb_retards) VALUES (?, ?, ?, ?)",
                m.getNom(), m.isActif(), m.getDateInscription(), m.getNbRetards());
    }

    public int update(Membre m) {
        return jdbcTemplate.update("UPDATE membres SET nom = ?, actif = ? WHERE id = ?",
                m.getNom(), m.isActif(), m.getId());
    }

    public int deleteById(Long id) {
        return jdbcTemplate.update("DELETE FROM membres WHERE id = ?", id);
    }

    public int count() {
        Integer n = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM membres", Integer.class);
        return n == null ? 0 : n;
    }

    public Double moyenne() {   // AVG ignore les NULL ; CAST pour avoir des décimales
        return jdbcTemplate.queryForObject("SELECT AVG(CAST(nb_retards AS DOUBLE)) FROM membres", Double.class);
    }
}
```

### Les méthodes à connaître
| Méthode | Pour | Renvoie |
|---|---|---|
| `query(sql, mapper, params...)` | SELECT **plusieurs** lignes | `List<T>` |
| `queryForObject(sql, Type.class, params...)` | SELECT **une valeur** (COUNT, AVG, MAX) | `T` |
| `queryForObject(sql, mapper, params...)` | SELECT **exactement une** ligne | `T` (⚠️ exception si 0 ligne) |
| `update(sql, params...)` | INSERT / UPDATE / DELETE | `int` (nb de lignes) |

- Les **`?`** sont remplacés **dans l'ordre** par les valeurs qui suivent → **plus d'injection SQL**.
- Plus de `try/catch`, plus de `close()`, plus de `while (rs.next())`.

### Le SQL utile
```sql
SELECT ... WHERE actif = TRUE AND date_inscription < ?           -- filtre (param : LocalDate.now().minusDays(n))
SELECT ... ORDER BY derniere_visite DESC NULLS LAST              -- tri décroissant, NULL à la fin
SELECT ... ORDER BY date_inscription ASC                         -- ⚠️ ancienneté DÉCROISSANTE = date CROISSANTE
SELECT AVG(CAST(col AS DOUBLE)) FROM t                           -- moyenne (ignore NULL)
SELECT COUNT(*) FROM t WHERE ...                                 -- compter
SELECT ... WHERE LOWER(nom) LIKE LOWER(?)                        -- param : "%" + texte + "%"
ALTER TABLE membres ADD COLUMN nb_retards INT;                   -- "adapter la table"
```

### Avant / après
```java
// AVANT : environ 20 lignes, fuites, injection
Connection c = DriverManager.getConnection(url, u, p);
Statement st = c.createStatement();
ResultSet rs = st.executeQuery("SELECT * FROM membres WHERE nom = '" + nom + "'");
while (rs.next()) { ... }

// APRÈS : 1 ligne, sûr
return jdbcTemplate.query("SELECT ... FROM membres WHERE nom = ?", mapper, nom);
```

---

## 9. Contrôleur REST

📁 [`td1-jdbc-membres/.../controller/MembreRestController.java`](td1-jdbc-membres/src/main/java/fr/miage/td1/controller/MembreRestController.java)

```java
@RestController                       // = @Controller + @ResponseBody : renvoie du JSON
public class MembreRestController {

    @GetMapping("/membres")                         public List<Membre> lister() { ... }
    @GetMapping("/membres/{id}")                    public Membre un(@PathVariable Long id) { ... }
    @GetMapping("/membres/recherche")               public List<Membre> r(@RequestParam String nom) { ... }  // ?nom=...
    @PostMapping("/membres")                        public void ajouter(@RequestBody Membre m) { ... }      // JSON → objet
    @PutMapping("/membres/{id}")                    public void modifier(@PathVariable Long id, @RequestBody Membre m) { ... }
    @DeleteMapping("/membres/{id}")                 public void supprimer(@PathVariable Long id) { ... }

    @GetMapping("/stats/moyenne-echecs")            // endpoint "déjà fourni" : il suffit d'appeler le service
    public double moyenne() { return service.moyenne(); }
}
```

| Annotation | Lit | Exemple |
|---|---|---|
| `@PathVariable` | un morceau du **chemin** | `/membres/3` |
| `@RequestParam` | un paramètre après **`?`** | `/recherche?nom=Alice` |
| `@RequestBody` | le **corps JSON** | POST / PUT |

- **Tester un GET :** dans le navigateur.
- **Tester un POST / PUT / DELETE :** avec Postman, ou :
  ```bash
  curl -X POST localhost:8080/membres -H "Content-Type: application/json" -d '{"nom":"Zoe","actif":true}'
  ```

---

# PARTIE C : EXERCICE 2 (APPLICATION WEB COMPLÈTE)

📁 Tout le code : [`td2-reservation-salles/`](td2-reservation-salles)

## 10. Jetty à la place de Tomcat

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-web</artifactId>   <!-- Boot 4.x : spring-boot-starter-webmvc -->
    <exclusions>
        <exclusion>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-tomcat</artifactId>
        </exclusion>
    </exclusions>
</dependency>
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-jetty</artifactId>
</dependency>
```
- **Pourquoi l'exclusion ?** Tomcat est **caché** dans le starter web (dépendance transitive).
- **Aucun code Java ne change** : Tomcat et Jetty suivent la même norme (Servlet / Jakarta EE).
- **Preuve :** la console affiche `Jetty started on port 8080`.
- Après modification du `pom.xml` : **Reload Maven** (icône 🔄 en haut à droite).

---

## 11. Enums

**Règle :** une liste entre parenthèses dans l'énoncé (« statut : Actif / Hors ligne / Maintenance ») → une **enum**.

```java
public enum TypeSalle { AMPHI, TD, TP }

public enum StatutSalle {                       // avec libellé (espaces / accents)
    DISPONIBLE("Disponible"), FERMEE("Fermée"), TRAVAUX("En travaux");

    private final String libelle;
    StatutSalle(String libelle) { this.libelle = libelle; }
    public String getLibelle() { return libelle; }
}
```
- `TypeSalle.values()` donne toutes les valeurs (pour un `<select>`).
- Comparer avec `==` : `salle.getStatut() == StatutSalle.DISPONIBLE`.
- Noms Java : `HORS_LIGNE` (pas d'espace ni d'accent).
- Thymeleaf : `${s.statut.libelle}` → « En travaux ».

---

## 12. Entités JPA

```java
@Entity                                                  // classe → table
public class Salle {
    @Id                                                  // clé primaire
    @GeneratedValue(strategy = GenerationType.IDENTITY)  // auto-incrément
    private Long id;

    @Column(nullable = false)                            // NOT NULL
    private String nom;

    @Enumerated(EnumType.STRING)                         // ⭐ stocke "TD", pas 1
    private TypeSalle type;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)       // pour <input type="date">
    private LocalDate dateRenovation;

    public Salle() { }                                   // ⭐ constructeur vide OBLIGATOIRE
    // getters / setters
}
```

| Annotation | Rôle |
|---|---|
| `@Entity` | la classe devient une table |
| `@Table(name = "salles")` | imposer un nom de table |
| `@Id` + `@GeneratedValue(IDENTITY)` | clé primaire générée |
| `@Column(nullable = false, unique = true, length = 50)` | contraintes de colonne |
| `@Enumerated(EnumType.STRING)` | enum stockée en texte (**toujours**) |
| `@Transient` | attribut **non** stocké |
| `@ManyToOne` + `@JoinColumn(name = "salle_id")` | relation (**seulement si demandée**) |

- **Noms :** `dateRenovation` → colonne `date_renovation` ; `Salle` → table `salle`.
- **« Entités indépendantes »** : pas de `@ManyToOne`, juste `private Long salleId;`.
- `boolean` → getter `isXxx()` ; `Integer` (et non `int`) si la valeur peut être vide.

---

## 13. Repositories Spring Data

```java
public interface SalleRepository extends JpaRepository<Salle, Long> {   // <Entité, type de l'id>
    List<Salle> findByType(TypeSalle type);
}
```
**CRUD offert :** `save` (INSERT si id null, UPDATE sinon), `findAll`, `findById` (→ Optional), `deleteById`, `count`, `existsById`.

### Requêtes par nom de méthode
`find` / `count` / `exists` / `delete` + **`By`** + `Attribut` + mots-clés

| Mot-clé | Exemple | SQL |
|---|---|---|
| (rien) | `findByType(t)` | `type = ?` |
| `And` / `Or` | `findByTypeAndStatut(t, s)` | `type = ? AND statut = ?` |
| `Containing` + `IgnoreCase` | `findByNomContainingIgnoreCase(x)` | `LOWER(nom) LIKE '%x%'` |
| `StartingWith` | `findByNomStartingWith(x)` | `nom LIKE 'x%'` |
| `GreaterThan` / `LessThanEqual` | `findByCapaciteGreaterThan(n)` | `capacite > ?` |
| `Between` | `findByDateBetween(d1, d2)` | `date BETWEEN ? AND ?` |
| `Before` / `After` | `findByDateBefore(d)` | `date < ?` |
| `In` | `findByStatutIn(liste)` | `statut IN (...)` |
| `IsNull` / `IsNotNull` | `findByEmailIsNull()` | `email IS NULL` |
| `True` / `False` | `findByActifTrue()` | `actif = TRUE` |
| `OrderBy...Desc` | `findAllByOrderByDateDesc()` | `ORDER BY date DESC` |
| `count` | `countBySalleId(id)` | `COUNT(*) ... WHERE salle_id = ?` |
| `exists` | `existsByEmailAndSalleId(e, id)` | vrai / faux |
| `delete` | `deleteBySalleId(id)` | ⚠️ méthode appelante en **`@Transactional`** |

⚠️ Le mot après `By` doit être **exactement** un attribut de l'entité (`salleId`, pas `salle_id`), sinon l'appli ne démarre pas.

### `@Query` (JPQL : on écrit les noms de **classes et attributs Java**)
```java
@Query("SELECT s FROM Salle s WHERE (:type IS NULL OR s.type = :type) "
     + "AND (:nom IS NULL OR LOWER(s.nom) LIKE LOWER(CONCAT('%', :nom, '%')))")
List<Salle> rechercher(@Param("type") TypeSalle type, @Param("nom") String nom);

@Query("SELECT AVG(r.nbParticipants) FROM Reservation r WHERE r.statut = :statut")
Double moyenne(@Param("statut") StatutReservation statut);
```

---

## 14. Service : règles métier

📁 [`ReservationService.java`](td2-reservation-salles/src/main/java/fr/miage/td2/service/ReservationService.java)

**Le schéma d'une règle :**
```java
if (regleViolee) {
    throw new IllegalArgumentException("Message clair pour l'utilisateur");
}
// ... save() n'est atteint que si toutes les règles passent
```

**Les règles typiques de l'examen :**
```java
// 1. Statut interdit ("hors ligne / maintenance : pas de nouvelle demande")
if (salle.getStatut() != StatutSalle.DISPONIBLE) throw new IllegalArgumentException("...");

// 2. Quota configurable ("ADMIN seulement si nb < acces.admin.max")
@Value("${reservation.max.par.jour}") private int max;
long nb = repo.countBySalleIdAndDateReservationAndStatut(id, date, StatutReservation.CONFIRMEE);
if (nb >= max) throw new IllegalArgumentException("Quota atteint");

// 3. Pas de doublon
boolean existe = repo.existsByEmailIgnoreCaseAndSalleIdAndDateReservationAndStatutIn(
        email, salleId, date, List.of(StatutReservation.EN_ATTENTE, StatutReservation.CONFIRMEE));
if (existe) throw new IllegalArgumentException("Déjà réservé");

// 4. Capacité / valeur max
if (r.getNbParticipants() > salle.getCapacite()) throw new IllegalArgumentException("...");

// Le service fixe lui-même les champs automatiques
r.setStatut(StatutReservation.EN_ATTENTE);
r.setDateDemande(LocalDate.now());
return repo.save(r);
```

- **Énoncé flou** (« accès actif ») → choisis une interprétation et **écris-la en commentaire**.
- **`@Transactional`** : plusieurs écritures en « tout ou rien » + obligatoire pour `deleteBy...`.

---

## 15. Contrôleur MVC

📁 [`SalleController.java`](td2-reservation-salles/src/main/java/fr/miage/td2/controller/SalleController.java)

```java
@Controller
public class SalleController {

    @ModelAttribute("types")                         // ajouté au Model de TOUTES les pages du contrôleur
    public TypeSalle[] types() { return TypeSalle.values(); }

    @GetMapping("/salles")                            // LISTE
    public String liste(Model model) {
        model.addAttribute("salles", service.listerToutes());   // "salles" ↔ ${salles}
        return "salles";                                         // templates/salles.html
    }

    @GetMapping("/salles/nouvelle")                   // FORMULAIRE VIDE
    public String nouveau(Model model) {
        model.addAttribute("salle", new Salle());
        return "salle-form";
    }

    @GetMapping("/salles/{id}/modifier")              // FORMULAIRE PRÉ-REMPLI
    public String modifier(@PathVariable Long id, Model model) {
        model.addAttribute("salle", service.trouver(id));
        return "salle-form";
    }

    @PostMapping("/salles")                           // ENREGISTRER (ajout + modif)
    public String enregistrer(@ModelAttribute("salle") Salle salle, Model model) {
        try {
            service.enregistrer(salle);
            return "redirect:/salles";                // ✅ PRG : redirect après un POST réussi
        } catch (IllegalArgumentException e) {
            model.addAttribute("erreur", e.getMessage());
            return "salle-form";                      // ❌ PAS de redirect (on garde message + saisie)
        }
    }

    @PostMapping("/salles/{id}/supprimer")            // SUPPRIMER (en POST !)
    public String supprimer(@PathVariable Long id) {
        service.supprimer(id);
        return "redirect:/salles";
    }
}
```

| Retour | Effet |
|---|---|
| `return "salles";` | affiche `templates/salles.html` |
| `return "redirect:/salles";` | le navigateur refait un **GET** `/salles` |

| Méthode HTTP | Usage |
|---|---|
| **GET** | afficher, rechercher (ne modifie rien) |
| **POST** | ajouter, modifier, supprimer |

`@ModelAttribute Salle salle` (en paramètre) : Spring fait `new Salle()`, puis appelle `setNom(...)`… avec les champs du formulaire.

---

## 16. Thymeleaf

| Syntaxe | Rôle | Exemple |
|---|---|---|
| `${x}` | donnée du Model | `${salles}` |
| `${s.nom}` | appelle `getNom()` | `${s.disponible}` → `isDisponible()` |
| `${s.statut?.libelle}` | sans plantage si null | |
| `*{champ}` | champ de `th:object` | `*{nom}` |
| `@{/url}` | URL | `@{/salles}` |
| `@{/a(p=${v})}` | paramètre `?` | → `/a?p=3` |
| `@{/a/{id}/b(id=${v})}` | variable de chemin | → `/a/3/b` |
| `${map[cle]}` | lire une Map | `${nomsSalles[r.salleId]}` |
| `#numbers.formatDecimal(v,1,2)` | 2 décimales | `1.50` |
| `#temporals.format(d,'dd/MM/yyyy')` | formater une date | |
| `cond ? 'a' : 'b'` | ternaire | |

| Attribut | Rôle |
|---|---|
| `th:each="s : ${salles}"` | boucle |
| `th:text` | texte |
| `th:if` / `th:unless` | afficher si / sauf si |
| `th:href` / `th:action` | lien / cible du formulaire |
| `th:object` + `th:field` | relier un formulaire à un objet |
| `th:value` / `th:selected` / `th:class` | attribut calculé |

### Liste
```html
<tr th:each="s : ${salles}">
    <td th:text="${s.nom}">nom</td>
    <td th:text="${s.statut?.libelle}">statut</td>
    <td>
        <a th:href="@{/reservations/nouvelle(salleId=${s.id})}">Réserver</a>
        <a th:href="@{/salles/{id}/modifier(id=${s.id})}">Modifier</a>
        <form th:action="@{/salles/{id}/supprimer(id=${s.id})}" method="post" style="display:inline">
            <button type="submit">Supprimer</button>
        </form>
    </td>
</tr>
<p th:if="${salles.isEmpty()}">Aucune salle.</p>
```

### Formulaire
```html
<p th:if="${erreur}" th:text="${erreur}" style="color:red">erreur</p>

<form th:action="@{/salles}" th:object="${salle}" method="post">
    <input type="hidden" th:field="*{id}">                 <!-- ⭐ sinon doublon à la modification -->
    <input type="text"   th:field="*{nom}" required>
    <input type="number" th:field="*{capacite}">
    <input type="date"   th:field="*{dateRenovation}">
    <select th:field="*{type}">
        <option th:each="t : ${types}" th:value="${t}" th:text="${t}"></option>
    </select>
    <button type="submit">Enregistrer</button>
</form>
```

### Parcourir une Map
```html
<tr th:each="m : ${moyennes}">
    <td th:text="${m.key}"></td>
    <td th:text="${#numbers.formatDecimal(m.value, 1, 2)}"></td>
</tr>
```

---

## 17. Recherche multi-critères

**Le principe :** `critere == null || condition` → critère vide = tout passe.

```java
public List<Salle> rechercher(TypeSalle type, StatutSalle statut, String nom) {
    String n = (nom == null || nom.isBlank()) ? null : nom.trim().toLowerCase();   // "" → null
    return repo.findAll().stream()
            .filter(s -> type == null   || s.getType() == type)
            .filter(s -> statut == null || s.getStatut() == statut)
            .filter(s -> n == null      || s.getNom().toLowerCase().contains(n))     // partiel
            .toList();
}
```

**Contrôleur :**
```java
@GetMapping("/salles")
public String liste(@RequestParam(required = false) TypeSalle type,
                    @RequestParam(required = false) StatutSalle statut,
                    @RequestParam(required = false) String nom, Model model) { ... }
```

**Formulaire** : en **GET**, avec des `name` = noms des `@RequestParam`, et une option vide :
```html
<form th:action="@{/salles}" method="get">
    <select name="type">
        <option value="">-- Tous --</option>
        <option th:each="t : ${types}" th:value="${t}" th:text="${t}" th:selected="${t == typeChoisi}"></option>
    </select>
    <input type="text" name="nom" th:value="${nomSaisi}">
    <button type="submit">Rechercher</button>
</form>
```

**Version JPQL :** voir [§13](#13-repositories-spring-data) (`(:x IS NULL OR ...)`).

---

## 18. HttpSession

HTTP est **sans état**. La session = **une case mémoire par visiteur** (cookie `JSESSIONID`).

```java
@GetMapping("/salles")
public String liste(@RequestParam(required = false) TypeSalle type, HttpSession session, Model model) {
    if (type != null) {
        session.setAttribute("dernierType", type);                // saisi → mémoriser
    } else {
        type = (TypeSalle) session.getAttribute("dernierType");   // rien → reprendre (cast !)
    }
    model.addAttribute("typeChoisi", type);                       // pour th:selected
    ...
}

@GetMapping("/salles/reset")
public String reset(HttpSession session) {
    session.removeAttribute("dernierType");
    return "redirect:/salles";
}
```

| Méthode | Rôle |
|---|---|
| `setAttribute(cle, val)` | ranger |
| `getAttribute(cle)` | reprendre (`Object`, `null` si absent) |
| `removeAttribute(cle)` | oublier une valeur |
| `invalidate()` | tout effacer (déconnexion) |

**Pré-remplir :** `th:selected="${t == typeChoisi}"` (select) ou `th:value="${nomSaisi}"` (texte).

---

## 19. Bonus `th:class`

```properties
salle.renovation.min=30
```
```java
// Contrôleur
@Value("${salle.renovation.min}") private long renovationMin;
model.addAttribute("renovationMin", renovationMin);

// Entité : valeur calculée
public long getAncienneteRenovationJours() {
    return ChronoUnit.DAYS.between(dateRenovation, LocalDate.now());
}
```
```html
<style> .rouge { color: red; text-decoration: underline; } </style>
<tr th:each="s : ${salles}" th:class="${s.ancienneteRenovationJours < renovationMin ? 'rouge' : ''}">
```

---

## 20. data.sql et console H2

```sql
INSERT INTO salle (nom, capacite, type, statut, date_renovation) VALUES
('Amphi A', 200, 'AMPHI', 'DISPONIBLE', '2022-09-01'),
('Salle 101', 30, 'TD', 'DISPONIBLE', '2026-11-20');
```
- Colonnes en **snake_case** (`date_renovation`, `salle_id`).
- Enums **en texte**, exactement comme dans l'enum.
- Dates `'AAAA-MM-JJ'`, booléens `TRUE` / `FALSE`, pas d'accents.
- **Avec JPA :** `spring.jpa.defer-datasource-initialization=true`.
- **Sans JPA (JdbcTemplate) :** `schema.sql` (CREATE TABLE) + `data.sql`, exécutés automatiquement.

**Console H2 :** http://localhost:8080/h2-console → JDBC URL = **la même** que `spring.datasource.url`, user `sa`, mot de passe vide.
```sql
SELECT * FROM SALLE;
```

---

# PARTIE D

## 21. ⚠️ Erreurs fréquentes et solutions

| Symptôme | Cause | Solution |
|---|---|---|
| **404 / Whitelabel Error Page** | contrôleur hors du package de `...Application`, ou mauvaise URL | ranger sous le package, vérifier `@GetMapping` |
| `Template might not exist` | `return "salles"` mais pas de `templates/salles.html` | même nom (sans `.html`) |
| Le **mot** « salles » s'affiche au lieu de la page | `@RestController` | `@Controller` |
| Page vide / `${x}` vide | `addAttribute("y")` ≠ `${x}` | même nom des deux côtés |
| `Table "SALLE" not found` | data.sql exécuté avant Hibernate | `spring.jpa.defer-datasource-initialization=true` |
| Erreur dans data.sql | colonne en camelCase, enum mal écrite | `snake_case`, `'TD'` exact |
| `No property 'xxx' found for type` | `findByXxx` avec un attribut inexistant | mot après `By` = attribut exact |
| `Could not resolve placeholder` | clé `@Value` absente / mal écrite | ajouter la clé dans `application.properties` |
| `@Value` vaut 0 | objet créé avec `new`, ou classe sans `@Service` | laisser Spring créer l'objet |
| `expected single matching bean but found 2` | deux implémentations | `@Primary` ou `@Qualifier` |
| La modification crée un **doublon** | pas de champ caché `id` | `<input type="hidden" th:field="*{id}">` |
| F5 ré-ajoute | pas de redirect après POST | `return "redirect:/..."` |
| Message d'erreur perdu | `redirect:` dans le `catch` | `return "formulaire"` + `addAttribute("erreur", ...)` |
| `NullPointerException` dans un tri | dates `null` | `Comparator.nullsLast(...)` |
| Moyenne fausse | NULL compté comme 0 (`getInt`, `int`) | `Integer` + `getObject(..., Integer.class)` + `filter(Objects::nonNull)` |
| Moyenne = 1 au lieu de 1.5 | division entière | `(double) total / n` |
| `TransactionRequiredException` sur `deleteBy...` | pas de transaction | `@Transactional` sur la méthode du service |
| `EmptyResultDataAccessException` | `queryForObject` sans résultat | `query(...)` + `findFirst()` |
| Date du formulaire non comprise | format | `@DateTimeFormat(iso = ISO.DATE)` |
| `Port 8080 already in use` | autre appli lancée | arrêter (■) ou `server.port=8081` |
| `release version 21 not supported` / `No compiler` | mauvais JDK | Project Structure → SDK 21 ; `JAVA_HOME` |
| Dépendances rouges dans IntelliJ | Maven pas rechargé | 🔄 Reload Maven project |

---

## 22. ✅ Checklist le jour de l'examen

**Exercice 1 (JDBC)**
- [ ] `git clone` + Open `pom.xml` as Project + lancer une fois.
- [ ] Commenter : fermetures, injection SQL, `printStackTrace`, identifiants en dur, `getInt` sur NULL, `null` renvoyé, code dupliqué.
- [ ] Clé ajoutée dans `application.properties` + `@Value` dans le service.
- [ ] Filtre (`filter`) puis tri (`sorted` + `reversed` / `nullsLast`).
- [ ] Moyenne : `filter(Objects::nonNull)` + `average().orElse(0)`, et vérification que le DAO lit bien avec `getObject(..., Integer.class)`.
- [ ] Endpoint existant branché sur la méthode du service.
- [ ] DAO réécrit avec `JdbcTemplate` + `RowMapper` en gardant **toutes** les méthodes.
- [ ] Table adaptée si besoin (`schema.sql` / `data.sql`).

**Exercice 2 (web)**
- [ ] start.spring.io (Web, Thymeleaf, JPA, H2), package corrigé.
- [ ] Jetty : exclusion de Tomcat + starter-jetty → `Jetty started`.
- [ ] `application.properties` : url H2, console, show-sql, **defer**, clés métier.
- [ ] Enums (+ libellé) et entités (`@Entity`, `@Id`, `@GeneratedValue`, `@Enumerated(STRING)`, constructeur vide).
- [ ] `data.sql` en snake_case.
- [ ] Repositories (`JpaRepository`, `countBy`, `existsBy`, `deleteBy`).
- [ ] Services : CRUD + moyenne groupée + règles (`throw`) + **commentaire « intérêt du service »**.
- [ ] Contrôleurs : GET liste / formulaire, POST enregistrer / supprimer, `redirect`, `try/catch`.
- [ ] Pages : liste (`th:each`), formulaire (`th:object`, `th:field`, **hidden id**), message d'erreur.
- [ ] Recherche : `@RequestParam(required = false)` + `x == null || ...` + formulaire GET.
- [ ] Session : `setAttribute` / `getAttribute` + `th:selected`.
- [ ] Bonus : `@Value` + getter calculé + `th:class`.
- [ ] Tester chaque fonctionnalité dans le navigateur + console H2.
