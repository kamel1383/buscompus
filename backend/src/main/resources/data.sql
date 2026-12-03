MERGE INTO ligne (id, numero, trajet) KEY(id) VALUES
(1, 'Ligne 1', 'Cité universitaire → Campus'),
(2, 'Ligne 2', 'Gare → Campus');

MERGE INTO arret (ligne_id, position, nom) KEY(ligne_id, position) VALUES
(1, 0, 'Cité universitaire'), (1, 1, 'Bibliothèque'), (1, 2, 'Campus'),
(2, 0, 'Gare'), (2, 1, 'Centre-ville'), (2, 2, 'Campus');

MERGE INTO depart (ligne_id, position, heure) KEY(ligne_id, position) VALUES
(1, 0, '07:30'), (1, 1, '08:00'), (1, 2, '08:30'),
(2, 0, '07:15'), (2, 1, '07:45'), (2, 2, '08:15');