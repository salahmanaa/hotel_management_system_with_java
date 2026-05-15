-- ============================================================================
-- HOTEL MANAGEMENT SYSTEM - SCHEMA DE BASE
-- Fichier: schema.sql
-- Description: Tables principales pour la gestion hôtelière
-- ============================================================================

-- Supprimer les tables si elles existent (pour réinitialisation)
DROP TABLE IF EXISTS reservations CASCADE;
DROP TABLE IF EXISTS rooms CASCADE;
DROP TABLE IF EXISTS clients CASCADE;

-- ============================================================================
-- TABLE: clients
-- Description: Stocke les informations des clients
-- ============================================================================
CREATE TABLE clients (
    client_id SERIAL PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Index pour recherche rapide par nom
CREATE INDEX idx_clients_name ON clients(name);

-- ============================================================================
-- TABLE: rooms
-- Description: Chambres de l'hôtel avec leur état
-- ============================================================================
CREATE TABLE rooms (
    room_id SERIAL PRIMARY KEY,
    room_number INTEGER NOT NULL UNIQUE,
    room_type VARCHAR(20) NOT NULL CHECK (room_type IN ('SINGLE', 'DOUBLE', 'SUITE')),
    is_reserved BOOLEAN DEFAULT FALSE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Index pour recherche rapide
CREATE INDEX idx_rooms_number ON rooms(room_number);
CREATE INDEX idx_rooms_reserved ON rooms(is_reserved);

-- ============================================================================
-- TABLE: reservations
-- Description: Réservations des clients
-- ============================================================================
CREATE TABLE reservations (
    reservation_id SERIAL PRIMARY KEY,
    client_id INTEGER NOT NULL REFERENCES clients(client_id) ON DELETE CASCADE,
    room_id INTEGER NOT NULL REFERENCES rooms(room_id) ON DELETE CASCADE,
    reservation_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    cancellation_date TIMESTAMP,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'CANCELLED', 'COMPLETED')),
    payment_status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (payment_status IN ('PENDING', 'SUCCESS', 'FAILED'))
);

-- Index pour recherche rapide
CREATE INDEX idx_reservations_status ON reservations(status);
CREATE INDEX idx_reservations_client ON reservations(client_id);
CREATE INDEX idx_reservations_room ON reservations(room_id);

-- Contrainte: Une chambre ne peut avoir qu'une seule réservation active
CREATE UNIQUE INDEX idx_unique_active_reservation 
ON reservations(room_id) 
WHERE status = 'ACTIVE';

-- ============================================================================
-- VUE: active_reservations
-- Description: Vue pratique des réservations actives
-- ============================================================================
CREATE OR REPLACE VIEW active_reservations AS
SELECT 
    r.reservation_id,
    c.name AS client_name,
    rm.room_number,
    rm.room_type,
    r.reservation_date,
    r.payment_status
FROM reservations r
JOIN clients c ON r.client_id = c.client_id
JOIN rooms rm ON r.room_id = rm.room_id
WHERE r.status = 'ACTIVE'
ORDER BY r.reservation_date DESC;

-- ============================================================================
-- DONNÉES INITIALES: Chambres de l'hôtel
-- ============================================================================
INSERT INTO rooms (room_number, room_type, is_reserved) VALUES
(101, 'SINGLE', FALSE),
(102, 'DOUBLE', FALSE),
(103, 'SUITE', FALSE);

-- ============================================================================
-- VÉRIFICATIONS
-- ============================================================================

-- Afficher les chambres créées
SELECT 
    '✅ Chambres créées:' as message,
    COUNT(*) as nombre_chambres
FROM rooms;

SELECT * FROM rooms ORDER BY room_number;

-- Afficher les tables créées
SELECT 
    '✅ Tables créées:' as message,
    COUNT(*) as nombre_tables
FROM information_schema.tables 
WHERE table_schema = 'public' 
AND table_type = 'BASE TABLE';

-- ============================================================================
-- FIN DU SCRIPT schema.sql
-- ============================================================================

-- Commandes utiles pour la gestion:
/*

-- Voir toutes les réservations actives
SELECT * FROM active_reservations;

-- Voir l'état des chambres
SELECT room_number, room_type, is_reserved FROM rooms;

-- Compter les réservations par statut
SELECT status, COUNT(*) FROM reservations GROUP BY status;

-- Réinitialiser toutes les chambres
UPDATE rooms SET is_reserved = FALSE;

-- Supprimer toutes les réservations
DELETE FROM reservations;

-- Supprimer tous les clients
DELETE FROM clients;

*/