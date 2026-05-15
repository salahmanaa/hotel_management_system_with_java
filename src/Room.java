import java.util.concurrent.locks.ReentrantLock;

public class Room {
    private int number;
    private RoomType type;
    private boolean reserved = false;
    public ReentrantLock lock = new ReentrantLock();

    public Room(int num, RoomType type) {
        this.number = num;
        this.type = type;
    }

    public int getNumber() {
        return number;
    }

    public RoomType getType() {
        return type;
    }

    public boolean isReserved() {
        return reserved;
    }

    public void reserve() {
        reserved = true;
    }

    public void release() {
        reserved = false;
    }
    
    // New method to set reserved status from database
    public void setReservedFromDB(boolean reserved) {
        this.reserved = reserved;
    }
}