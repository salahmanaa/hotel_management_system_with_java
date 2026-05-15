import java.util.function.Consumer;

public class ClientTask implements Runnable {

    private final String name;
    private final Hotel hotel;
    private Room room;  // chambre actuelle du client
    private Consumer<String> logger;  // Pour envoyer les logs à la GUI

    // Constructeur pour la GUI
    public ClientTask(String name, Hotel hotel, Room room, Consumer<String> logger) {
        this.name = name;
        this.hotel = hotel;
        this.room = room;
        this.logger = logger;
    }
    
    // Constructeur pour le mode console (compatibilité)
    public ClientTask(String name, Hotel hotel, Room room) {
        this(name, hotel, room, System.out::println);
    }

    private void log(String message) {
        if (logger != null) {
            logger.accept(message);
        } else {
            System.out.println(message);
        }
    }

    @Override
    public void run() {
        log(name + " 🔍 veut réserver la chambre " + room.getNumber() + " (" + room.getType() + ")");

        boolean reserved = hotel.reserverRoom(name, room);

        if (!reserved) {
            log(name + " ❌ réservation échouée pour la chambre " + room.getNumber());
            return;
        }

        try { Thread.sleep(1000); } catch (InterruptedException e) {}

        // Tentative de changement de chambre
        Room newRoom = hotel.getAvailableRoom();  
        if (newRoom != null && !newRoom.equals(room)) {
            log(name + " 🔄 tente de changer de chambre " + room.getNumber() + " → " + newRoom.getNumber());
            boolean changed = hotel.changeRoom(name, room, newRoom);
            if (changed) {
                log(name + " ✅ a changé de chambre " + room.getNumber() + " → " + newRoom.getNumber());
                room = newRoom; 
            } else {
                log(name + " ❌ impossible de changer de chambre");
            }
        } else {
            log(name + " ℹ️  aucune autre chambre disponible pour changement");
        }

        try { Thread.sleep(1000); } catch (InterruptedException e) {}

        // Annulation finale
        log(name + " 🗑️ annule la chambre " + room.getNumber());
        hotel.cancelReservation(name, room);
        log(name + " ✅ annulation terminée");
    }
}