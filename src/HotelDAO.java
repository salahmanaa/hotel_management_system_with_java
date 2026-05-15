import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class HotelDAO {
    
    // Insert or get client
    public int getOrCreateClient(String clientName) throws SQLException {
        String selectSQL = "SELECT client_id FROM clients WHERE name = ?";
        String insertSQL = "INSERT INTO clients (name) VALUES (?) RETURNING client_id";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement selectStmt = conn.prepareStatement(selectSQL)) {
            
            selectStmt.setString(1, clientName);
            ResultSet rs = selectStmt.executeQuery();
            
            if (rs.next()) {
                return rs.getInt("client_id");
            }
            
            // Client doesn't exist, create it
            try (PreparedStatement insertStmt = conn.prepareStatement(insertSQL)) {
                insertStmt.setString(1, clientName);
                ResultSet insertRs = insertStmt.executeQuery();
                if (insertRs.next()) {
                    return insertRs.getInt("client_id");
                }
            }
        }
        throw new SQLException("Failed to create client");
    }
    
    // Get room by number
    public Room getRoomByNumber(int roomNumber) throws SQLException {
        String sql = "SELECT * FROM rooms WHERE room_number = ?";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, roomNumber);
            ResultSet rs = stmt.executeQuery();
            
            if (rs.next()) {
                RoomType type = RoomType.valueOf(rs.getString("room_type"));
                Room room = new Room(roomNumber, type);
                room.setReservedFromDB(rs.getBoolean("is_reserved"));
                return room;
            }
        }
        return null;
    }
    
    // Get all rooms
    public List<Room> getAllRooms() throws SQLException {
        List<Room> rooms = new ArrayList<>();
        String sql = "SELECT * FROM rooms ORDER BY room_number";
        
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            
            while (rs.next()) {
                int number = rs.getInt("room_number");
                RoomType type = RoomType.valueOf(rs.getString("room_type"));
                boolean reserved = rs.getBoolean("is_reserved");
                
                Room room = new Room(number, type);
                room.setReservedFromDB(reserved);
                rooms.add(room);
            }
        }
        return rooms;
    }
    
    // Reserve a room (intégré avec le système de paiement)
    public HotelDAO.ReservationResult reserveRoom(String clientName, int roomNumber, boolean paymentSuccess) throws SQLException {
        Connection conn = null;
        try {
            conn = DatabaseConnection.getConnection();
            conn.setAutoCommit(false);
            
            // Check if room is available
            String checkSQL = "SELECT is_reserved FROM rooms WHERE room_number = ? FOR UPDATE";
            try (PreparedStatement checkStmt = conn.prepareStatement(checkSQL)) {
                checkStmt.setInt(1, roomNumber);
                ResultSet rs = checkStmt.executeQuery();
                
                if (!rs.next() || rs.getBoolean("is_reserved")) {
                    conn.rollback();
                    return new ReservationResult(false, 0, "Room already reserved");
                }
            }
            
            // Get or create client
            int clientId = getOrCreateClientWithConnection(conn, clientName);
            
            // Update room status
            String updateRoomSQL = "UPDATE rooms SET is_reserved = TRUE WHERE room_number = ?";
            try (PreparedStatement updateStmt = conn.prepareStatement(updateRoomSQL)) {
                updateStmt.setInt(1, roomNumber);
                updateStmt.executeUpdate();
            }
            
            // Create reservation
            String insertSQL = "INSERT INTO reservations (client_id, room_id, payment_status, status) " +
                             "SELECT ?, room_id, ?, 'ACTIVE' FROM rooms WHERE room_number = ? " +
                             "RETURNING reservation_id";
            
            int reservationId;
            try (PreparedStatement insertStmt = conn.prepareStatement(insertSQL)) {
                insertStmt.setInt(1, clientId);
                insertStmt.setString(2, paymentSuccess ? "SUCCESS" : "FAILED");
                insertStmt.setInt(3, roomNumber);
                
                ResultSet rs = insertStmt.executeQuery();
                if (rs.next()) {
                    reservationId = rs.getInt("reservation_id");
                } else {
                    throw new SQLException("Failed to create reservation");
                }
            }
            
            conn.commit();
            return new ReservationResult(true, reservationId, "Reservation successful");
            
        } catch (SQLException e) {
            if (conn != null) {
                try {
                    conn.rollback();
                } catch (SQLException ex) {
                    ex.printStackTrace();
                }
            }
            throw e;
        } finally {
            if (conn != null) {
                conn.setAutoCommit(true);
            }
        }
    }
    
    // Cancel reservation
    public boolean cancelReservation(String clientName, int roomNumber) throws SQLException {
        Connection conn = null;
        try {
            conn = DatabaseConnection.getConnection();
            conn.setAutoCommit(false);
            
            // Update reservation status
            String updateReservationSQL = 
                "UPDATE reservations SET status = 'CANCELLED', cancellation_date = CURRENT_TIMESTAMP " +
                "WHERE client_id = (SELECT client_id FROM clients WHERE name = ?) " +
                "AND room_id = (SELECT room_id FROM rooms WHERE room_number = ?) " +
                "AND status = 'ACTIVE'";
            
            try (PreparedStatement stmt = conn.prepareStatement(updateReservationSQL)) {
                stmt.setString(1, clientName);
                stmt.setInt(2, roomNumber);
                int updated = stmt.executeUpdate();
                
                if (updated == 0) {
                    conn.rollback();
                    return false;
                }
            }
            
            // Update room status
            String updateRoomSQL = "UPDATE rooms SET is_reserved = FALSE WHERE room_number = ?";
            try (PreparedStatement stmt = conn.prepareStatement(updateRoomSQL)) {
                stmt.setInt(1, roomNumber);
                stmt.executeUpdate();
            }
            
            conn.commit();
            return true;
            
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
    
    // Change room
    public boolean changeRoom(String clientName, int oldRoomNumber, int newRoomNumber) throws SQLException {
        Connection conn = null;
        try {
            conn = DatabaseConnection.getConnection();
            conn.setAutoCommit(false);
            
            // Check if old room is reserved by this client and new room is available
            String checkSQL = "SELECT " +
                "(SELECT is_reserved FROM rooms WHERE room_number = ?) as old_reserved, " +
                "(SELECT is_reserved FROM rooms WHERE room_number = ?) as new_reserved, " +
                "(SELECT COUNT(*) FROM reservations r " +
                " JOIN clients c ON r.client_id = c.client_id " +
                " JOIN rooms rm ON r.room_id = rm.room_id " +
                " WHERE c.name = ? AND rm.room_number = ? AND r.status = 'ACTIVE') as has_reservation";
            
            try (PreparedStatement checkStmt = conn.prepareStatement(checkSQL)) {
                checkStmt.setInt(1, oldRoomNumber);
                checkStmt.setInt(2, newRoomNumber);
                checkStmt.setString(3, clientName);
                checkStmt.setInt(4, oldRoomNumber);
                
                ResultSet rs = checkStmt.executeQuery();
                if (rs.next()) {
                    boolean oldReserved = rs.getBoolean("old_reserved");
                    boolean newReserved = rs.getBoolean("new_reserved");
                    int hasReservation = rs.getInt("has_reservation");
                    
                    if (!oldReserved || newReserved || hasReservation == 0) {
                        conn.rollback();
                        return false;
                    }
                }
            }
            
            // Cancel old reservation
            cancelReservationWithConnection(conn, clientName, oldRoomNumber);
            
            // Create new reservation
            int clientId = getOrCreateClientWithConnection(conn, clientName);
            String insertSQL = "INSERT INTO reservations (client_id, room_id, payment_status, status) " +
                             "SELECT ?, room_id, 'SUCCESS', 'ACTIVE' FROM rooms WHERE room_number = ?";
            
            try (PreparedStatement insertStmt = conn.prepareStatement(insertSQL)) {
                insertStmt.setInt(1, clientId);
                insertStmt.setInt(2, newRoomNumber);
                insertStmt.executeUpdate();
            }
            
            // Update room statuses
            String updateSQL = "UPDATE rooms SET is_reserved = CASE " +
                             "WHEN room_number = ? THEN FALSE " +
                             "WHEN room_number = ? THEN TRUE END " +
                             "WHERE room_number IN (?, ?)";
            
            try (PreparedStatement updateStmt = conn.prepareStatement(updateSQL)) {
                updateStmt.setInt(1, oldRoomNumber);
                updateStmt.setInt(2, newRoomNumber);
                updateStmt.setInt(3, oldRoomNumber);
                updateStmt.setInt(4, newRoomNumber);
                updateStmt.executeUpdate();
            }
            
            conn.commit();
            return true;
            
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
    
    // Get payment statistics (legacy - use PaymentDAO instead)
    @Deprecated
    public PaymentStats getPaymentStats() throws SQLException {
        String sql = "SELECT " +
                    "COUNT(*) as total, " +
                    "SUM(CASE WHEN payment_status = 'SUCCESS' THEN 1 ELSE 0 END) as success, " +
                    "SUM(CASE WHEN payment_status = 'FAILED' THEN 1 ELSE 0 END) as failed " +
                    "FROM reservations";
        
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            
            if (rs.next()) {
                return new PaymentStats(
                    rs.getInt("total"),
                    rs.getInt("success"),
                    rs.getInt("failed")
                );
            }
        }
        return new PaymentStats(0, 0, 0);
    }
    
    // Helper method to get or create client with existing connection
    private int getOrCreateClientWithConnection(Connection conn, String clientName) throws SQLException {
        String selectSQL = "SELECT client_id FROM clients WHERE name = ?";
        
        try (PreparedStatement selectStmt = conn.prepareStatement(selectSQL)) {
            selectStmt.setString(1, clientName);
            ResultSet rs = selectStmt.executeQuery();
            
            if (rs.next()) {
                return rs.getInt("client_id");
            }
        }
        
        String insertSQL = "INSERT INTO clients (name) VALUES (?) RETURNING client_id";
        try (PreparedStatement insertStmt = conn.prepareStatement(insertSQL)) {
            insertStmt.setString(1, clientName);
            ResultSet rs = insertStmt.executeQuery();
            if (rs.next()) {
                return rs.getInt("client_id");
            }
        }
        
        throw new SQLException("Failed to create client");
    }
    
    // Helper method to cancel reservation with existing connection
    private void cancelReservationWithConnection(Connection conn, String clientName, int roomNumber) throws SQLException {
        String sql = "UPDATE reservations SET status = 'CANCELLED', cancellation_date = CURRENT_TIMESTAMP " +
                    "WHERE client_id = (SELECT client_id FROM clients WHERE name = ?) " +
                    "AND room_id = (SELECT room_id FROM rooms WHERE room_number = ?) " +
                    "AND status = 'ACTIVE'";
        
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, clientName);
            stmt.setInt(2, roomNumber);
            stmt.executeUpdate();
        }
    }
    
    // Inner class for reservation result
    public static class ReservationResult {
        public final boolean success;
        public final int reservationId;
        public final String message;
        
        public ReservationResult(boolean success, int reservationId, String message) {
            this.success = success;
            this.reservationId = reservationId;
            this.message = message;
        }
    }
    
    // Inner class for payment statistics (legacy)
    @Deprecated
    public static class PaymentStats {
        public final int total;
        public final int success;
        public final int failed;
        
        public PaymentStats(int total, int success, int failed) {
            this.total = total;
            this.success = success;
            this.failed = failed;
        }
    }
}