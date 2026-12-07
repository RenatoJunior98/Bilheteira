-- Demo data (MySQL). Accounts: admin / demo1234 (ADMIN) and cliente / demo1234 (USER).

INSERT INTO estadio (estadioID) VALUES (1);

INSERT INTO zona (zonaID, portao, taxa, lugaresTotalZona, estadioID_zona) VALUES
(1, 1, 1.8, 2000, 1), (2, 2, 1.8, 2000, 1), (3, 3, 1.2, 1800, 1), (4, 4, 1.2, 1800, 1),
(5, 5, 1.8, 2000, 1), (6, 6, 1.8, 2000, 1), (7, 7, 1.2, 1800, 1), (8, 8, 1.2, 1800, 1),
(9, 9, 1.0, 2800, 1), (10, 10, 1.5, 2800, 1), (11, 11, 1.5, 2800, 1), (12, 12, 1.0, 2800, 1),
(13, 13, 1.0, 2500, 1), (14, 14, 1.1, 2500, 1), (15, 15, 1.1, 2500, 1), (16, 16, 1.0, 2500, 1),
(17, 17, 1.0, 2800, 1), (18, 18, 1.5, 2800, 1), (19, 19, 1.5, 2800, 1), (20, 20, 1.0, 2800, 1),
(21, 21, 1.0, 2500, 1), (22, 22, 1.1, 2500, 1), (23, 23, 1.1, 2500, 1), (24, 24, 1.0, 2500, 1);

INSERT INTO utilizador (userID, username, email, passHash, role) VALUES
(1, 'admin',   'admin@example.com',   '$2a$12$jzMlWbnA7Ms56ryf9C44euisWszMWvNoK.2oO9gF419zNn5sqjSYe', 'ADMIN'),
(2, 'cliente', 'cliente@example.com', '$2a$12$jzMlWbnA7Ms56ryf9C44euisWszMWvNoK.2oO9gF419zNn5sqjSYe', 'USER');

INSERT INTO evento (eventoID, nome, dia, precoBase) VALUES
(1, 'Portugal x Espanha', DATE_ADD(DATE(NOW()), INTERVAL 30 DAY) + INTERVAL 20 HOUR, 25.00),
(2, 'Concerto de Verão', DATE_ADD(DATE(NOW()), INTERVAL 60 DAY) + INTERVAL 21 HOUR, 40.00);

-- Every zone is attached to every event; the concert closes the zones behind the stage (9-12).
INSERT INTO evento_zona (eventoID_ev_zon, zonaID_ev_zon, isIndisponivel)
SELECT e.eventoID, z.zonaID, (e.eventoID = 2 AND z.zonaID BETWEEN 9 AND 12)
FROM evento e CROSS JOIN zona z;

INSERT INTO bilhete (codigo, userID_bilhete, eventoZonaID_bilhete)
SELECT 'K7PQ2MXR4H', 2, eventoZonaID FROM evento_zona WHERE eventoID_ev_zon = 1 AND zonaID_ev_zon = 14;
INSERT INTO bilhete (codigo, userID_bilhete, eventoZonaID_bilhete)
SELECT 'W3HN8TZC6P', 2, eventoZonaID FROM evento_zona WHERE eventoID_ev_zon = 1 AND zonaID_ev_zon = 8;
