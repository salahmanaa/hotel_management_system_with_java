import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class PaymentDAO {
    
    // Enregistrer un paiement
    public Payment processPayment(String clientName, int roomNumber, String roomType, 
                                  boolean isWeekend) throws SQLException {
        Connection conn = null;
        long startTime = System.currentTimeMillis();
        
        try {
            conn = DatabaseConnection.getConnection();
            conn.setAutoCommit(false);
            
            // Obtenir le prix de la chambre
            BigDecimal amount = getRoomPrice(conn, roomType, isWeekend);
            
            // Simuler le traitement du paiement
            boolean paymentSuccess = PaymentService.pay();
            long processingTime = System.currentTimeMillis() - startTime;
            
            String paymentStatus = paymentSuccess ? "SUCCESS" : "FAILED";
            String failureReason = paymentSuccess ? null : "Payment gateway declined transaction";
            
            // Insérer le paiement
            String insertSQL = "INSERT INTO payments (reservation_id, client_name, room_number, " +
                             "amount, payment_method, payment_status, processing_time, failure_reason) " +
                             "VALUES (NULL, ?, ?, ?, 'CREDIT_CARD', ?, ?, ?) RETURNING payment_id, transaction_id";
            
            int paymentId;
            String transactionId;
            
            try (PreparedStatement stmt = conn.prepareStatement(insertSQL)) {
                stmt.setString(1, clientName);
                stmt.setInt(2, roomNumber);
                stmt.setBigDecimal(3, amount);
                stmt.setString(4, paymentStatus);
                stmt.setLong(5, processingTime);
                stmt.setString(6, failureReason);
                
                ResultSet rs = stmt.executeQuery();
                if (rs.next()) {
                    paymentId = rs.getInt("payment_id");
                    transactionId = rs.getString("transaction_id");
                } else {
                    throw new SQLException("Failed to insert payment");
                }
            }
            
            conn.commit();
            
            return new Payment(paymentId, transactionId, clientName, roomNumber, 
                             amount, paymentStatus, processingTime, failureReason);
            
        } catch (SQLException e) {
            if (conn != null) {
                conn.rollback();
            }
            throw e;
        } finally {
            if (conn != null) {
                conn.setAutoCommit(true);
            }
        }
    }
    
    // Lier un paiement à une réservation
    public void linkPaymentToReservation(int paymentId, int reservationId) throws SQLException {
        String sql = "UPDATE payments SET reservation_id = ? WHERE payment_id = ?";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, reservationId);
            stmt.setInt(2, paymentId);
            stmt.executeUpdate();
        }
    }
    
    // Obtenir le prix d'une chambre
    private BigDecimal getRoomPrice(Connection conn, String roomType, boolean isWeekend) 
            throws SQLException {
        String sql = "SELECT get_room_price(?, ?) as price";
        
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, roomType);
            stmt.setBoolean(2, isWeekend);
            
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return rs.getBigDecimal("price");
            }
        }
        return BigDecimal.ZERO;
    }
    
    // Rembourser un paiement
    public boolean refundPayment(String transactionId, String reason) throws SQLException {
        String sql = "UPDATE payments SET payment_status = 'REFUNDED', " +
                    "failure_reason = ? WHERE transaction_id = ? AND payment_status = 'SUCCESS'";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, "REFUND: " + reason);
            stmt.setString(2, transactionId);
            
            int updated = stmt.executeUpdate();
            return updated > 0;
        }
    }
    
    // Obtenir les statistiques de paiement
    public PaymentStats getPaymentStats() throws SQLException {
        String sql = "SELECT * FROM payment_statistics";
        
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            
            if (rs.next()) {
                return new PaymentStats(
                    rs.getInt("total_payments"),
                    rs.getInt("successful_payments"),
                    rs.getInt("failed_payments"),
                    rs.getInt("pending_payments"),
                    rs.getInt("refunded_payments"),
                    rs.getBigDecimal("total_revenue"),
                    rs.getLong("avg_processing_time")
                );
            }
        }
        return new PaymentStats(0, 0, 0, 0, 0, BigDecimal.ZERO, 0);
    }
    
    // Obtenir les paiements récents
    public List<Payment> getRecentPayments(int limit) throws SQLException {
        List<Payment> payments = new ArrayList<>();
        String sql = "SELECT payment_id, transaction_id, client_name, room_number, amount, " +
                    "payment_status, payment_date, processing_time, failure_reason " +
                    "FROM payments ORDER BY payment_date DESC LIMIT ?";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, limit);
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                payments.add(new Payment(
                    rs.getInt("payment_id"),
                    rs.getString("transaction_id"),
                    rs.getString("client_name"),
                    rs.getInt("room_number"),
                    rs.getBigDecimal("amount"),
                    rs.getString("payment_status"),
                    rs.getLong("processing_time"),
                    rs.getString("failure_reason")
                ));
            }
        }
        return payments;
    }
    
    // Obtenir les statistiques par type de chambre
    public List<RoomTypeStats> getPaymentsByRoomType() throws SQLException {
        List<RoomTypeStats> stats = new ArrayList<>();
        String sql = "SELECT * FROM payments_by_room_type ORDER BY total_revenue DESC";
        
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            
            while (rs.next()) {
                stats.add(new RoomTypeStats(
                    rs.getString("room_type"),
                    rs.getInt("total_payments"),
                    rs.getInt("successful_payments"),
                    rs.getBigDecimal("total_revenue")
                ));
            }
        }
        return stats;
    }
    
    // Obtenir les statistiques quotidiennes
    public List<DailyStats> getDailyStats(int days) throws SQLException {
        List<DailyStats> stats = new ArrayList<>();
        String sql = "SELECT * FROM daily_payment_stats LIMIT ?";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, days);
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                stats.add(new DailyStats(
                    rs.getDate("payment_day"),
                    rs.getInt("total_payments"),
                    rs.getInt("successful_payments"),
                    rs.getBigDecimal("daily_revenue")
                ));
            }
        }
        return stats;
    }
    
    // Mettre à jour les tarifs
    public void updateRoomPrice(String roomType, BigDecimal basePrice, 
                               BigDecimal weekendPrice) throws SQLException {
        String sql = "UPDATE room_prices SET base_price = ?, weekend_price = ?, " +
                    "updated_at = CURRENT_TIMESTAMP WHERE room_type = ?";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setBigDecimal(1, basePrice);
            stmt.setBigDecimal(2, weekendPrice);
            stmt.setString(3, roomType);
            stmt.executeUpdate();
        }
    }
    
    // Classes internes pour les données
    public static class Payment {
        public final int paymentId;
        public final String transactionId;
        public final String clientName;
        public final int roomNumber;
        public final BigDecimal amount;
        public final String status;
        public final long processingTime;
        public final String failureReason;
        
        public Payment(int paymentId, String transactionId, String clientName, 
                      int roomNumber, BigDecimal amount, String status, 
                      long processingTime, String failureReason) {
            this.paymentId = paymentId;
            this.transactionId = transactionId;
            this.clientName = clientName;
            this.roomNumber = roomNumber;
            this.amount = amount;
            this.status = status;
            this.processingTime = processingTime;
            this.failureReason = failureReason;
        }
    }
    
    public static class PaymentStats {
        public final int totalPayments;
        public final int successfulPayments;
        public final int failedPayments;
        public final int pendingPayments;
        public final int refundedPayments;
        public final BigDecimal totalRevenue;
        public final long avgProcessingTime;
        
        public PaymentStats(int total, int success, int failed, int pending, 
                          int refunded, BigDecimal revenue, long avgTime) {
            this.totalPayments = total;
            this.successfulPayments = success;
            this.failedPayments = failed;
            this.pendingPayments = pending;
            this.refundedPayments = refunded;
            this.totalRevenue = revenue;
            this.avgProcessingTime = avgTime;
        }
    }
    
    public static class RoomTypeStats {
        public final String roomType;
        public final int totalPayments;
        public final int successfulPayments;
        public final BigDecimal totalRevenue;
        
        public RoomTypeStats(String type, int total, int success, BigDecimal revenue) {
            this.roomType = type;
            this.totalPayments = total;
            this.successfulPayments = success;
            this.totalRevenue = revenue;
        }
    }
    
    public static class DailyStats {
        public final Date date;
        public final int totalPayments;
        public final int successfulPayments;
        public final BigDecimal dailyRevenue;
        
        public DailyStats(Date date, int total, int success, BigDecimal revenue) {
            this.date = date;
            this.totalPayments = total;
            this.successfulPayments = success;
            this.dailyRevenue = revenue;
        }
    }
}
