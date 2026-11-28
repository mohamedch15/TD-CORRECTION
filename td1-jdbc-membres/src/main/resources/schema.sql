-- Table UNIQUE du TD (comme à l'examen : "utilisez uniquement la table X, en l'adaptant si nécessaire").
-- "Adapter" = ajouter ici une colonne qui manque (ex : nb_retards), puis compléter data.sql.
CREATE TABLE membres (
    id               BIGINT AUTO_INCREMENT PRIMARY KEY,
    nom              VARCHAR(100) NOT NULL,
    email            VARCHAR(100),
    actif            BOOLEAN      NOT NULL,
    date_inscription DATE,              -- sert à calculer l'ancienneté
    derniere_visite  TIMESTAMP,         -- NULL = jamais venu
    nb_retards       INT                -- NULL = NON RENSEIGNÉ (différent de 0 !)
);
