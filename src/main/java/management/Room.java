package management;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.*;
import interfaces.ID;
import static storage.Checks.*;

public class Room implements ID, Serializable {
    private static final long serialVersionUID = 1L;
    private final String id;
    private final String roomNumber;
    private final int capacity;
    private BigDecimal dailyCharge;

    public Room(String id, String roomNumber, int capacity, BigDecimal dailyCharge) {
        this.id = text(id, "id");
        this.roomNumber = text(roomNumber, "roomNumber");
        this.capacity = positive(capacity);
        this.dailyCharge = money(dailyCharge);
    }

    public String getID() { return id; }
    public String getRoomNumber() { return roomNumber; }
    public int getCapacity() { return capacity; }
    public BigDecimal getDailyCharge() { return dailyCharge; }

    public enum Type { GENERAL, CABIN, ICU, VIP }
    private Type type = Type.GENERAL;
    private boolean underMaintenance;
    private final ArrayList<Admission> active = new ArrayList<>();

    public Type getType() { return type; }
    public void setType(Type value) {
        if (!active.isEmpty()) throw new IllegalStateException("Room is occupied");
        type = Objects.requireNonNull(value);
    }

    public void setDailyCharge(BigDecimal rate) { dailyCharge = money(rate); }
    public boolean isFull() { return active.size() == capacity; }
    public boolean isAvailable() { return getAvailableBeds() > 0; }
    public int getAvailableBeds() { return underMaintenance ? 0 : capacity - active.size(); }
    public boolean isUnderMaintenance() { return underMaintenance; }

    public void setUnderMaintenance(boolean value) {
        if (value && !active.isEmpty()) throw new IllegalStateException("Room is occupied");
        underMaintenance = value;
    }

    void occupy(Admission admission) { active.add(admission); }
    void release(Admission admission) { active.remove(admission); }
    public List<Admission> getActiveAdmissions() { return List.copyOf(active); }
}
