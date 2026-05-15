INSERT INTO rooms (room_number, room_type, is_reserved) VALUES
-- Étage 1: Chambres SINGLE (101-105)
-- (101, 102, 103 existent déjà)
(104, 'SINGLE', FALSE),
(105, 'SINGLE', FALSE),

-- Étage 2: Chambres DOUBLE (201-205)
(201, 'DOUBLE', FALSE),
(202, 'DOUBLE', FALSE),
(203, 'DOUBLE', FALSE),
(204, 'DOUBLE', FALSE),
(205, 'DOUBLE', FALSE),

-- Étage 3: Chambres SUITE (301-305)
(301, 'SUITE', FALSE),
(302, 'SUITE', FALSE),
(303, 'SUITE', FALSE),
(304, 'SUITE', FALSE),
(305, 'SUITE', FALSE);

-- Vérifier les chambres ajoutées
SELECT 'Chambres ajoutées avec succès!' as message;
SELECT COUNT(*) as total_chambres FROM rooms;
SELECT room_type, COUNT(*) as nombre FROM rooms GROUP BY room_type;