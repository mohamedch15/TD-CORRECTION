-- Les tables sont créées par Hibernate à partir des @Entity :
--   classe Salle       -> table salle
--   classe Reservation -> table reservation
--   attribut camelCase -> colonne snake_case  (dateRenovation -> date_renovation, salleId -> salle_id)
-- Les enums (EnumType.STRING) s'écrivent en TEXTE, exactement comme dans l'enum.
-- Pas d'accents ici (problèmes d'encodage possibles sous Windows).

INSERT INTO salle (nom, batiment, capacite, type, statut, date_renovation) VALUES
('Amphi A',  'Batiment 1', 200, 'AMPHI', 'DISPONIBLE', '2022-09-01'),
('Salle 101','Batiment 1',  30, 'TD',    'DISPONIBLE', '2026-11-20'),
('Labo 3',   'Batiment 2',  20, 'TP',    'TRAVAUX',    '2025-01-15'),
('Salle 202','Batiment 2',  35, 'TD',    'FERMEE',     '2026-11-25');

INSERT INTO reservation (nom_responsable, email, salle_id, creneau, date_reservation, nb_participants, statut) VALUES
('Alice Martin', 'alice@miage.fr', 1, 'MATIN',      '2026-12-01', 150, 'CONFIRMEE'),
('Bob Durand',   'bob@miage.fr',   1, 'APRES_MIDI', '2026-12-01',  80, 'EN_ATTENTE'),
('Chloe Petit',  'chloe@miage.fr', 2, 'MATIN',      '2026-12-02',  25, 'CONFIRMEE');

-- Moyennes attendues (réservations par salle, groupées par type) :
--   AMPHI : 2 / 1 = 2.0     TD : (1 + 0) / 2 = 0.5     TP : 0 / 1 = 0.0
