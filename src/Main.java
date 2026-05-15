import java.sql.SQLException;
import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class Main {

    private static HotelDAO dao = new HotelDAO();
    private static PaymentDAO paymentDAO = new PaymentDAO();

    public static void main(String[] args) {

        Scanner sc = new Scanner(System.in);

        try {
            // Test database connection
            DatabaseConnection.getConnection();
            
            // Load rooms from database
            List<Room> rooms = dao.getAllRooms();
            
            if (rooms.isEmpty()) {
                System.out.println("⚠️  Aucune chambre trouvée dans la base de données");
                System.out.println("📝 Assurez-vous d'avoir exécuté les scripts schema.sql et payment-schema.sql");
                return;
            }

            // Create hotel
            Hotel hotel = new Hotel(rooms);
            hotel.syncRoomsFromDB();

            int choice;

            do {
                showMenu();
                
                System.out.print("Votre choix : ");
                
                while (!sc.hasNextInt()) {
                    System.out.println("❌ Veuillez entrer un nombre valide");
                    sc.next();
                    System.out.print("Votre choix : ");
                }
                choice = sc.nextInt();

                switch (choice) {

                    case 1:
                        System.out.println("\n🎬 Simulation en cours...");
                        
                        ExecutorService simPool = Executors.newFixedThreadPool(3);
                        
                        simPool.execute(new ClientTask("Client1", hotel, rooms.get(0)));
                        simPool.execute(new ClientTask("Client2", hotel, rooms.get(1)));
                        simPool.execute(new ClientTask("Client3", hotel, rooms.get(2)));
                        
                        simPool.shutdown();
                        try {
                            simPool.awaitTermination(10, java.util.concurrent.TimeUnit.SECONDS);
                            System.out.println("\n✅ Simulation terminée !");
                            hotel.syncRoomsFromDB();
                        } catch (InterruptedException e) {
                            System.out.println("❌ Simulation interrompue");
                        }
                        break;

                    case 2:
                        System.out.print("\n👤 Nom du client : ");
                        String name = sc.next();

                        Room roomToReserve = chooseRoom(sc, rooms);
                        if (roomToReserve != null) {
                            hotel.reserverRoom(name, roomToReserve);
                            hotel.syncRoomsFromDB();
                        }
                        break;

                    case 3:
                        System.out.print("\n👤 Nom du client : ");
                        String cname = sc.next();

                        System.out.println("\n🔑 Ancienne chambre :");
                        Room oldRoom = chooseRoom(sc, rooms);

                        System.out.println("\n🔑 Nouvelle chambre :");
                        Room newRoom = chooseRoom(sc, rooms);

                        if (oldRoom != null && newRoom != null) {
                            hotel.changeRoom(cname, oldRoom, newRoom);
                            hotel.syncRoomsFromDB();
                        }
                        break;

                    case 4:
                        System.out.print("\n👤 Nom du client : ");
                        String cancelName = sc.next();

                        Room cancelRoom = chooseRoom(sc, rooms);
                        if (cancelRoom != null) {
                            hotel.cancelReservation(cancelName, cancelRoom);
                            hotel.syncRoomsFromDB();
                        }
                        break;

                    case 5:
                        hotel.syncRoomsFromDB();
                        System.out.println("\n╔════════════════════════════════╗");
                        System.out.println("║   📋 ÉTAT DES CHAMBRES        ║");
                        System.out.println("╚════════════════════════════════╝");
                        for (Room r : rooms) {
                            System.out.printf("  🚪 Chambre %d (%s) → %s%n",
                                r.getNumber(),
                                r.getType(),
                                r.isReserved() ? "❌ Réservée" : "✅ Libre"
                            );
                        }
                        break;

                    case 6:
                        displayPaymentStatistics();
                        break;
                        
                    case 7:
                        displayRecentPayments();
                        break;
                        
                    case 8:
                        displayRoomTypesRevenue();
                        break;
                        
                    case 9:
                        displayAllReservations();
                        break;
                        
                    case 10:
                        updateRoomPrices(sc);
                        break;

                    case 0:
                        System.out.println("\n👋 Fermeture du système...");
                        displayPaymentStatistics();
                        DatabaseConnection.closeConnection();
                        break;

                    default:
                        System.out.println("❌ Choix invalide, veuillez réessayer");
                }

            } while (choice != 0);

        } catch (SQLException e) {
            System.err.println("❌ Erreur de connexion à la base de données: " + e.getMessage());
            System.err.println("Vérifiez que PostgreSQL est lancé et que les paramètres de connexion sont corrects");
        } finally {
            sc.close();
        }
    }

    private static void showMenu() {
        System.out.println("\n╔═══════════════════════════════════════╗");
        System.out.println("║       🏨 HOTEL MANAGEMENT SYSTEM     ║");
        System.out.println("╚═══════════════════════════════════════╝");
        System.out.println("  1️⃣   Simulation automatique (3 clients)");
        System.out.println("  2️⃣   Réserver une chambre");
        System.out.println("  3️⃣   Changer de chambre");
        System.out.println("  4️⃣   Annuler une réservation");
        System.out.println("  5️⃣   Afficher les chambres");
        System.out.println("  6️⃣   📊 Statistiques de paiement");
        System.out.println("  7️⃣   💳 Paiements récents");
        System.out.println("  8️⃣   💰 Revenus par type de chambre");
        System.out.println("  9️⃣   📜 Historique des réservations");
        System.out.println("  🔟  💲 Gérer les tarifs");
        System.out.println("  0️⃣   Quitter");
        System.out.println("═══════════════════════════════════════");
    }

    private static void displayPaymentStatistics() {
        try {
            PaymentDAO.PaymentStats stats = paymentDAO.getPaymentStats();
            
            System.out.println("\n╔═════════════════════════════════════════════════╗");
            System.out.println("║        📊 STATISTIQUES DE PAIEMENT              ║");
            System.out.println("╚═════════════════════════════════════════════════╝");
            
            System.out.println("\n┌─── 💳 TRANSACTIONS ────────────────────────────┐");
            System.out.printf("│  Total paiements      : %5d                    │%n", stats.totalPayments);
            System.out.printf("│  ✅ Réussis          : %5d (%s%%)             │%n", 
                stats.successfulPayments, 
                stats.totalPayments > 0 ? String.format("%.1f", (stats.successfulPayments * 100.0 / stats.totalPayments)) : "0.0");
            System.out.printf("│  ❌ Échoués          : %5d (%s%%)             │%n", 
                stats.failedPayments,
                stats.totalPayments > 0 ? String.format("%.1f", (stats.failedPayments * 100.0 / stats.totalPayments)) : "0.0");
            System.out.printf("│  ⏳ En attente       : %5d                    │%n", stats.pendingPayments);
            System.out.printf("│  💵 Remboursés       : %5d                    │%n", stats.refundedPayments);
            System.out.println("└────────────────────────────────────────────────┘");
            
            System.out.println("\n┌─── 💰 REVENUS ─────────────────────────────────┐");
            System.out.printf("│  Total revenus        : %,.2f MAD             │%n", stats.totalRevenue);
            System.out.printf("│  Revenu moyen/trans.  : %,.2f MAD             │%n", 
                stats.successfulPayments > 0 ? 
                stats.totalRevenue.doubleValue() / stats.successfulPayments : 0.0);
            System.out.println("└────────────────────────────────────────────────┘");
            
            System.out.println("\n┌─── ⏱️  PERFORMANCE ─────────────────────────────┐");
            System.out.printf("│  Temps moyen traitement : %d ms                │%n", stats.avgProcessingTime);
            System.out.println("└────────────────────────────────────────────────┘\n");
            
        } catch (SQLException e) {
            System.err.println("❌ Erreur lors de la récupération des statistiques: " + e.getMessage());
        }
    }
    
    private static void displayRecentPayments() {
        try {
            List<PaymentDAO.Payment> payments = paymentDAO.getRecentPayments(15);
            
            System.out.println("\n╔═══════════════════════════════════════════════════════════╗");
            System.out.println("║          💳 PAIEMENTS RÉCENTS (15 derniers)               ║");
            System.out.println("╚═══════════════════════════════════════════════════════════╝\n");
            
            if (payments.isEmpty()) {
                System.out.println("  Aucun paiement trouvé");
                return;
            }
            
            for (PaymentDAO.Payment p : payments) {
                String statusIcon = p.status.equals("SUCCESS") ? "✅" : 
                                   p.status.equals("FAILED") ? "❌" : 
                                   p.status.equals("REFUNDED") ? "💵" : "⏳";
                
                System.out.printf("%s [%s] %s - Chambre %d - %,.2f MAD (%dms)%n",
                    statusIcon, 
                    p.transactionId,
                    p.clientName,
                    p.roomNumber,
                    p.amount,
                    p.processingTime
                );
                
                if (p.failureReason != null) {
                    System.out.println("   └─ Raison: " + p.failureReason);
                }
            }
            System.out.println();
            
        } catch (SQLException e) {
            System.err.println("❌ Erreur lors de la récupération des paiements: " + e.getMessage());
        }
    }
    
    private static void displayRoomTypesRevenue() {
        try {
            List<PaymentDAO.RoomTypeStats> stats = paymentDAO.getPaymentsByRoomType();
            
            System.out.println("\n╔═══════════════════════════════════════════════════════════╗");
            System.out.println("║          💰 REVENUS PAR TYPE DE CHAMBRE                   ║");
            System.out.println("╚═══════════════════════════════════════════════════════════╝\n");
            
            if (stats.isEmpty()) {
                System.out.println("  Aucune donnée disponible");
                return;
            }
            
            for (PaymentDAO.RoomTypeStats s : stats) {
                double successRate = s.totalPayments > 0 ? 
                    (s.successfulPayments * 100.0 / s.totalPayments) : 0.0;
                
                System.out.printf("🏨 %-10s | Paiements: %3d | Réussis: %3d (%.1f%%) | Revenu: %,.2f MAD%n",
                    s.roomType,
                    s.totalPayments,
                    s.successfulPayments,
                    successRate,
                    s.totalRevenue
                );
            }
            System.out.println();
            
        } catch (SQLException e) {
            System.err.println("❌ Erreur lors de la récupération des revenus: " + e.getMessage());
        }
    }
    
    private static void displayAllReservations() {
        try {
            java.sql.Connection conn = DatabaseConnection.getConnection();
            String sql = "SELECT r.reservation_id, c.name, rm.room_number, rm.room_type, " +
                        "r.reservation_date, r.status, r.payment_status " +
                        "FROM reservations r " +
                        "JOIN clients c ON r.client_id = c.client_id " +
                        "JOIN rooms rm ON r.room_id = rm.room_id " +
                        "ORDER BY r.reservation_date DESC LIMIT 20";
            
            java.sql.Statement stmt = conn.createStatement();
            java.sql.ResultSet rs = stmt.executeQuery(sql);
            
            System.out.println("\n╔═══════════════════════════════════════════════════════════╗");
            System.out.println("║          📜 HISTORIQUE DES RÉSERVATIONS (20 dernières)    ║");
            System.out.println("╚═══════════════════════════════════════════════════════════╝");
            
            boolean hasResults = false;
            while (rs.next()) {
                hasResults = true;
                int id = rs.getInt("reservation_id");
                String client = rs.getString("name");
                int roomNum = rs.getInt("room_number");
                String roomType = rs.getString("room_type");
                String date = rs.getString("reservation_date");
                String status = rs.getString("status");
                String paymentStatus = rs.getString("payment_status");
                
                String statusIcon = status.equals("ACTIVE") ? "✅" : 
                                   status.equals("CANCELLED") ? "❌" : "✔️";
                String paymentIcon = paymentStatus.equals("SUCCESS") ? "💳" : "⚠️";
                
                System.out.printf("%s [#%d] %s - Chambre %d (%s) - %s %s%n",
                    statusIcon, id, client, roomNum, roomType, paymentIcon, date.substring(0, 19));
            }
            
            if (!hasResults) {
                System.out.println("  Aucune réservation trouvée");
            }
            
            rs.close();
            stmt.close();
            
        } catch (SQLException e) {
            System.err.println("❌ Erreur lors de la récupération de l'historique: " + e.getMessage());
        }
    }
    
    private static void updateRoomPrices(Scanner sc) {
        try {
            System.out.println("\n╔═══════════════════════════════════════╗");
            System.out.println("║     💲 GESTION DES TARIFS             ║");
            System.out.println("╚═══════════════════════════════════════╝");
            
            System.out.println("\n1. SINGLE");
            System.out.println("2. DOUBLE");
            System.out.println("3. SUITE");
            System.out.print("\nType de chambre à modifier : ");
            
            int typeChoice = sc.nextInt();
            String roomType;
            
            switch (typeChoice) {
                case 1: roomType = "SINGLE"; break;
                case 2: roomType = "DOUBLE"; break;
                case 3: roomType = "SUITE"; break;
                default:
                    System.out.println("❌ Choix invalide");
                    return;
            }
            
            System.out.print("Prix de base (semaine) : ");
            double basePrice = sc.nextDouble();
            
            System.out.print("Prix weekend : ");
            double weekendPrice = sc.nextDouble();
            
            paymentDAO.updateRoomPrice(
                roomType, 
                new java.math.BigDecimal(basePrice),
                new java.math.BigDecimal(weekendPrice)
            );
            
            System.out.println("✅ Tarifs mis à jour avec succès !");
            
        } catch (SQLException e) {
            System.err.println("❌ Erreur lors de la mise à jour des tarifs: " + e.getMessage());
        } catch (InputMismatchException e) {
            System.out.println("❌ Veuillez entrer des nombres valides");
            sc.nextLine(); // Clear buffer
        }
    }

    private static Room chooseRoom(Scanner sc, List<Room> rooms) {
        System.out.println("\n🚪 Chambres disponibles :");
        for (Room r : rooms) {
            System.out.printf("   • %d (%s) - %s%n", 
                r.getNumber(), 
                r.getType(),
                r.isReserved() ? "❌ Réservée" : "✅ Libre");
        }

        System.out.print("➡️  Numéro de chambre : ");
        
        while (!sc.hasNextInt()) {
            System.out.println("❌ Veuillez entrer un numéro valide");
            sc.next();
            System.out.print("➡️  Numéro de chambre : ");
        }
        int number = sc.nextInt();

        for (Room r : rooms) {
            if (r.getNumber() == number) {
                return r;
            }
        }

        System.out.println("❌ Chambre inexistante");
        return null;
    }
}