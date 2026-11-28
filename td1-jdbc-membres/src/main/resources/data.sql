INSERT INTO membres (nom, email, actif, date_inscription, derniere_visite, nb_retards) VALUES
('Alice', 'alice@miage.fr', TRUE,  '2020-03-15', '2026-11-27 10:00:00', 2),
('Bob',   'bob@miage.fr',   TRUE,  '2026-09-01', '2026-10-02 18:30:00', NULL),
('Chloe', 'chloe@miage.fr', FALSE, '2019-01-10', '2025-05-20 09:15:00', 5),
('David', 'david@miage.fr', TRUE,  '2023-06-30', NULL,                  0),
('Emma',  'emma@miage.fr',  TRUE,  '2018-11-02', '2026-06-01 14:00:00', 4);

-- Résultats attendus (au 28/11/2026, membre.fidelite.min=365) :
--  fidèles (actifs + ancienneté > 365 j) : Emma, Alice, David   (Bob : trop récent, Chloe : inactive)
--  moyenne des retards en IGNORANT NULL : (2 + 5 + 0 + 4) / 4 = 2.75
--  (si on comptait Bob comme 0 : 11 / 5 = 2.2  -> FAUX)
