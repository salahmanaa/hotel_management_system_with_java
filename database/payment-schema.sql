-- ============================================================================
-- HOTEL MANAGEMENT SYSTEM - SYSTÈME DE PAIEMENT
-- Fichier: payment-schema.sql
-- Description: Tables et fonctions pour la gestion des paiements
-- IMPORTANT: Exécuter schema.sql AVANT ce fichier!
-- ============================================================================

-- Supprimer les tables si elles existent
DROP TABLE IF EXISTS payments CASCADE;
DROP TABLE IF EXISTS room_prices CASCADE;

-- ============================================================================
-- TABLE: payments
-- Description: Historique complet de tous les paiements
-- ============================================================================
CREATE TABLE payments (
    payment_id SERIAL PRIMARY KEY,
    reservation_id INTEGER REFERENCES reservations(reservation_id) ON DELETE SET NULL,
    client_name VARCHAR(100) NOT NULL,
    room_number INTEGER NOT NULL,
    amount DECIMAL(10, 2) DEFAULT 0.00,
    payment_method VARCHAR(50) DEFAULT 'CREDIT_CARD',
    payment_status VARCHAR(20) NOT NULL CHECK (payment_status IN ('PENDING', 'PROCESSING', 'SUCCESS', 'FAILED', 'REFUNDED')),
    payment_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    processing_time INTEGER,
    failure_reason VARCHAR(255),
    transaction_id VARCHAR(100) UNIQUE
);

-- Index pour recherche rapide
CREATE INDEX idx_payments_status ON payments(payment_status);
CREATE INDEX idx_payments_date ON payments(payment_date);
CREATE INDEX idx_payments_client ON payments(client_name);
CREATE INDEX idx_payments_reservation ON payments(reservation_id);
CREATE INDEX idx_payments_transaction ON payments(transaction_id);

-- ============================================================================
-- TABLE: room_prices
-- Description: Tarification des chambres
-- ============================================================================
CREATE TABLE room_prices (
    price_id SERIAL PRIMARY KEY,
    room_type VARCHAR(20) NOT NULL UNIQUE CHECK (room_type IN ('SINGLE', 'DOUBLE', 'SUITE')),
    base_price DECIMAL(10, 2) NOT NULL,
    weekend_price DECIMAL(10, 2),
    currency VARCHAR(3) DEFAULT 'MAD',
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- ============================================================================
-- DONNÉES INITIALES: Tarifs des chambres
-- ============================================================================
INSERT INTO room_prices (room_type, base_price, weekend_price) VALUES
('SINGLE', 500.00, 600.00),
('DOUBLE', 800.00, 950.00),
('SUITE', 1500.00, 1800.00);

-- ============================================================================
-- FONCTION: Générer un ID de transaction unique
-- ============================================================================
CREATE OR REPLACE FUNCTION generate_transaction_id()
RETURNS TEXT AS $$
BEGIN
    RETURN 'TXN-' || TO_CHAR(NOW(), 'YYYYMMDD') || '-' || 
           LPAD(NEXTVAL('payments_payment_id_seq')::TEXT, 6, '0');
END;
$$ LANGUAGE plpgsql;

-- ============================================================================
-- TRIGGER: Auto-génération du transaction_id
-- ============================================================================
CREATE OR REPLACE FUNCTION set_transaction_id()
RETURNS TRIGGER AS $$
BEGIN
    IF NEW.transaction_id IS NULL THEN
        NEW.transaction_id := generate_transaction_id();
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER before_payment_insert
BEFORE INSERT ON payments
FOR EACH ROW
EXECUTE FUNCTION set_transaction_id();

-- ============================================================================
-- FONCTION: Obtenir le prix d'une chambre
-- ============================================================================
CREATE OR REPLACE FUNCTION get_room_price(p_room_type VARCHAR, is_weekend BOOLEAN DEFAULT FALSE)
RETURNS DECIMAL AS $$
DECLARE
    room_price DECIMAL;
BEGIN
    IF is_weekend THEN
        SELECT weekend_price INTO room_price 
        FROM room_prices 
        WHERE room_type = p_room_type;
    ELSE
        SELECT base_price INTO room_price 
        FROM room_prices 
        WHERE room_type = p_room_type;
    END IF;
    
    RETURN COALESCE(room_price, 0.00);
END;
$$ LANGUAGE plpgsql;

-- ============================================================================
-- VUE: payment_statistics
-- Description: Statistiques globales des paiements
-- ============================================================================
CREATE OR REPLACE VIEW payment_statistics AS
SELECT 
    COUNT(*) as total_payments,
    SUM(CASE WHEN payment_status = 'SUCCESS' THEN 1 ELSE 0 END) as successful_payments,
    SUM(CASE WHEN payment_status = 'FAILED' THEN 1 ELSE 0 END) as failed_payments,
    SUM(CASE WHEN payment_status = 'PENDING' THEN 1 ELSE 0 END) as pending_payments,
    SUM(CASE WHEN payment_status = 'REFUNDED' THEN 1 ELSE 0 END) as refunded_payments,
    SUM(CASE WHEN payment_status = 'SUCCESS' THEN amount ELSE 0 END) as total_revenue,
    AVG(CASE WHEN payment_status = 'SUCCESS' THEN processing_time ELSE NULL END) as avg_processing_time
FROM payments;

-- ============================================================================
-- VUE: recent_payments
-- Description: 50 derniers paiements
-- ============================================================================
CREATE OR REPLACE VIEW recent_payments AS
SELECT 
    p.payment_id,
    p.client_name,
    p.room_number,
    p.amount,
    p.payment_method,
    p.payment_status,
    p.payment_date,
    p.processing_time,
    p.transaction_id,
    r.reservation_id,
    r.status as reservation_status
FROM payments p
LEFT JOIN reservations r ON p.reservation_id = r.reservation_id
ORDER BY p.payment_date DESC
LIMIT 50;

-- ============================================================================
-- VUE: payments_by_room_type
-- Description: Statistiques par type de chambre
-- ============================================================================
CREATE OR REPLACE VIEW payments_by_room_type AS
SELECT 
    rm.room_type,
    COUNT(p.payment_id) as total_payments,
    SUM(CASE WHEN p.payment_status = 'SUCCESS' THEN 1 ELSE 0 END) as successful_payments,
    SUM(CASE WHEN p.payment_status = 'SUCCESS' THEN p.amount ELSE 0 END) as total_revenue
FROM payments p
LEFT JOIN rooms rm ON p.room_number = rm.room_number
WHERE rm.room_type IS NOT NULL
GROUP BY rm.room_type
ORDER BY total_revenue DESC;

-- ============================================================================
-- VUE: daily_payment_stats
-- Description: Statistiques quotidiennes
-- ============================================================================
CREATE OR REPLACE VIEW daily_payment_stats AS
SELECT 
    DATE(payment_date) as payment_day,
    COUNT(*) as total_payments,
    SUM(CASE WHEN payment_status = 'SUCCESS' THEN 1 ELSE 0 END) as successful_payments,
    SUM(CASE WHEN payment_status = 'SUCCESS' THEN amount ELSE 0 END) as daily_revenue
FROM payments
GROUP BY DATE(payment_date)
ORDER BY payment_day DESC;

-- ============================================================================
-- VUE: financial_report
-- Description: Rapport financier mensuel
-- ============================================================================
CREATE OR REPLACE VIEW financial_report AS
SELECT 
    DATE_TRUNC('month', p.payment_date) as month,
    COUNT(DISTINCT p.client_name) as unique_clients,
    COUNT(p.payment_id) as total_transactions,
    SUM(CASE WHEN p.payment_status = 'SUCCESS' THEN 1 ELSE 0 END) as successful_transactions,
    SUM(CASE WHEN p.payment_status = 'FAILED' THEN 1 ELSE 0 END) as failed_transactions,
    SUM(CASE WHEN p.payment_status = 'SUCCESS' THEN p.amount ELSE 0 END) as total_revenue,
    AVG(CASE WHEN p.payment_status = 'SUCCESS' THEN p.amount ELSE NULL END) as avg_transaction_amount,
    AVG(CASE WHEN p.payment_status = 'SUCCESS' THEN p.processing_time ELSE NULL END) as avg_processing_time
FROM payments p
GROUP BY DATE_TRUNC('month', p.payment_date)
ORDER BY month DESC;

-- ============================================================================
-- VUE: payment_performance
-- Description: Performance du système de paiement
-- ============================================================================
CREATE OR REPLACE VIEW payment_performance AS
SELECT 
    payment_status,
    COUNT(*) as count,
    ROUND(100.0 * COUNT(*) / SUM(COUNT(*)) OVER (), 2) as percentage,
    AVG(processing_time) as avg_time_ms,
    MIN(processing_time) as min_time_ms,
    MAX(processing_time) as max_time_ms
FROM payments
WHERE processing_time IS NOT NULL
GROUP BY payment_status
ORDER BY count DESC;

-- ============================================================================
-- VÉRIFICATIONS
-- ============================================================================

-- Afficher les tarifs
SELECT 
    '✅ Tarifs des chambres:' as message;

SELECT 
    room_type,
    base_price || ' MAD' as prix_semaine,
    weekend_price || ' MAD' as prix_weekend
FROM room_prices
ORDER BY base_price;

-- Afficher les vues créées
SELECT 
    '✅ Vues créées:' as message,
    COUNT(*) as nombre_vues
FROM information_schema.views 
WHERE table_schema = 'public';

-- Test de la fonction get_room_price
SELECT 
    '✅ Test fonction get_room_price:' as message;

SELECT 
    'SINGLE semaine' as type,
    get_room_price('SINGLE', FALSE) || ' MAD' as prix
UNION ALL
SELECT 
    'SINGLE weekend',
    get_room_price('SINGLE', TRUE) || ' MAD'
UNION ALL
SELECT 
    'DOUBLE semaine',
    get_room_price('DOUBLE', FALSE) || ' MAD'
UNION ALL
SELECT 
    'SUITE weekend',
    get_room_price('SUITE', TRUE) || ' MAD';

-- ============================================================================
-- FIN DU SCRIPT payment-schema.sql
-- ============================================================================

-- Commandes utiles:
/*

-- Voir toutes les statistiques
SELECT * FROM payment_statistics;

-- Voir les paiements récents
SELECT * FROM recent_payments LIMIT 10;

-- Voir les revenus par type de chambre
SELECT * FROM payments_by_room_type;

-- Voir les stats du jour
SELECT * FROM daily_payment_stats WHERE payment_day = CURRENT_DATE;

-- Voir le rapport mensuel
SELECT * FROM financial_report;

-- Tester un paiement manuel
INSERT INTO payments (client_name, room_number, amount, payment_status, processing_time)
VALUES ('Test Client', 101, 500.00, 'SUCCESS', 1234);

-- Voir le transaction_id généré
SELECT transaction_id, client_name, amount FROM payments ORDER BY payment_id DESC LIMIT 1;

-- Modifier un tarif
UPDATE room_prices 
SET base_price = 550.00, weekend_price = 650.00, updated_at = CURRENT_TIMESTAMP
WHERE room_type = 'SINGLE';

*/