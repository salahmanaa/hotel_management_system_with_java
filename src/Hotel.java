import java.sql.SQLException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;

public class Hotel {
    private List<Room> rooms;
    private Semaphore availableRooms;
    private HotelDAO dao;
    private PaymentDAO paymentDAO;

    public Hotel(List<Room> rooms) {
        this.rooms = rooms;
        this.availableRooms = new Semaphore(rooms.size());
        this.dao = new HotelDAO();
        this.paymentDAO = new PaymentDAO();
    }

    public boolean reserverRoom(String clientName, Room room) {
        try {
            if (!availableRooms.tryAcquire(2, TimeUnit.SECONDS)) {
                System.out.println(clientName + " désolé hotel plein");
                return false;
            }

            if (room.lock.tryLock(2, TimeUnit.SECONDS)) {
                try {
                    if (room.isReserved()) {
                        availableRooms.release();
                        System.out.println(clientName + " chambre " + room.getNumber() + " est déjà réservée");
                        return false;
                    }

                    // Traiter le paiement
                    System.out.println("💳 Paiement en cours...");
                    boolean isWeekend = isWeekend();
                    
                    PaymentDAO.Payment payment;
                    try {
                        payment = paymentDAO.processPayment(
                            clientName, 
                            room.getNumber(), 
                            room.getType().toString(),
                            isWeekend
                        );
                        
                        System.out.println("📝 Transaction: " + payment.transactionId);
                        System.out.println("💰 Montant: " + payment.amount + " MAD");
                        System.out.println("⏱️  Temps de traitement: " + payment.processingTime + "ms");
                        
                    } catch (SQLException e) {
                        availableRooms.release();
                        System.err.println("❌ Erreur traitement paiement: " + e.getMessage());
                        return false;
                    }
                    
                    if (!payment.status.equals("SUCCESS")) {
                        availableRooms.release();
                        System.out.println("❌ Paiement échoué: " + payment.failureReason);
                        return false;
                    }

                    // Créer la réservation dans la DB
                    try {
                        HotelDAO.ReservationResult dbSuccess = dao.reserveRoom(clientName, room.getNumber(), true);
                        if (dbSuccess != null) {
                            room.reserve();
                            System.out.println(clientName + " ✅ chambre " + room.getNumber() + " réservée");
                            return true;
                        } else {
                            // Rembourser si la réservation échoue
                            paymentDAO.refundPayment(payment.transactionId, 
                                "Reservation failed in database");
                            availableRooms.release();
                            System.out.println("❌ Erreur réservation DB - Paiement remboursé");
                            return false;
                        }
                    } catch (SQLException e) {
                        availableRooms.release();
                        System.err.println("❌ Erreur DB: " + e.getMessage());
                        return false;
                    }

                } finally {
                    room.lock.unlock();
                }
            } else {
                availableRooms.release();
                System.out.println(clientName + " chambre " + room.getNumber() + " est verrouillée");
                return false;
            }
        } catch (InterruptedException e) {
            return false;
        }
    }

    public void cancelReservation(String clientName, Room room) {
        room.lock.lock();
        try {
            if (room.isReserved()) {
                // Annuler dans la base de données
                try {
                    boolean dbSuccess = dao.cancelReservation(clientName, room.getNumber());
                    if (dbSuccess) {
                        room.release();
                        availableRooms.release();
                        System.out.println(clientName + " ✅ annule chambre " + room.getNumber());
                        
                        // Note: Le remboursement pourrait être géré ici si nécessaire
                        System.out.println("💵 Remboursement sera traité sous 5-7 jours ouvrables");
                    } else {
                        System.out.println("❌ Erreur annulation DB");
                    }
                } catch (SQLException e) {
                    System.err.println("❌ Erreur DB: " + e.getMessage());
                }
            }
        } finally {
            room.lock.unlock();
        }
    }

    public boolean changeRoom(String clientName, Room oldRoom, Room newRoom) {
        Room first = oldRoom.getNumber() < newRoom.getNumber() ? oldRoom : newRoom;
        Room second = first == oldRoom ? newRoom : oldRoom;

        try {
            if (first.lock.tryLock(2, TimeUnit.SECONDS)) {
                try {
                    if (second.lock.tryLock(2, TimeUnit.SECONDS)) {
                        try {
                            if (!oldRoom.isReserved() || newRoom.isReserved()) {
                                System.out.println(clientName + " impossible de changer");
                                return false;
                            }

                            // Changer dans la base de données
                            try {
                                boolean dbSuccess = dao.changeRoom(clientName, oldRoom.getNumber(), newRoom.getNumber());
                                if (dbSuccess) {
                                    oldRoom.release();
                                    newRoom.reserve();
                                    System.out.println(clientName + " ✅ changement chambre " 
                                        + oldRoom.getNumber() + " → " + newRoom.getNumber());
                                    System.out.println("💡 Pas de frais supplémentaires pour le changement");
                                    return true;
                                } else {
                                    System.out.println("❌ Erreur changement DB");
                                    return false;
                                }
                            } catch (SQLException e) {
                                System.err.println("❌ Erreur DB: " + e.getMessage());
                                return false;
                            }

                        } finally {
                            second.lock.unlock();
                        }
                    }
                } finally {
                    first.lock.unlock();
                }
            }
        } catch (InterruptedException e) {}

        System.out.println(clientName + " changement échoué");
        return false;
    }

    public Room getAvailableRoom() {
        for (Room room : rooms) {
            if (room.lock.tryLock()) {
                try {
                    if (!room.isReserved()) {
                        return room;
                    }
                } finally {
                    room.lock.unlock();
                }
            }
        }
        return null;
    }
    
    // Synchroniser les chambres depuis la DB
    public void syncRoomsFromDB() {
        try {
            List<Room> dbRooms = dao.getAllRooms();
            for (Room dbRoom : dbRooms) {
                for (Room room : rooms) {
                    if (room.getNumber() == dbRoom.getNumber()) {
                        room.setReservedFromDB(dbRoom.isReserved());
                        break;
                    }
                }
            }
            System.out.println("✅ Chambres synchronisées avec la base de données");
        } catch (SQLException e) {
            System.err.println("❌ Erreur synchronisation: " + e.getMessage());
        }
    }
    
    // Vérifier si c'est le weekend
    private boolean isWeekend() {
        DayOfWeek day = LocalDate.now().getDayOfWeek();
        return day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY;
    }
}