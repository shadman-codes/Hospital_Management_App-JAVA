package management;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.*;
import interfaces.ID;
import storage.Checks;

public class Room implements ID, Serializable {
    private final String id;
    private final String roomNumber;
    private int capacity;
    private String customType;
    private BigDecimal dailyCharge;

    public Room(String id, String roomNumber, int capacity, BigDecimal dailyCharge) {
        this.id = Checks.text(id, "id");
        this.roomNumber = Checks.text(roomNumber, "roomNumber");
        this.capacity = Checks.positive(capacity);
        this.dailyCharge = Checks.money(dailyCharge);
    }

    public String getID() { return id; }
    public String getRoomNumber() { return roomNumber; }
    public int getCapacity() { return capacity; }
    public BigDecimal getDailyCharge() { return dailyCharge; }

    public enum Type { GENERAL, CABIN, ICU, VIP }
    private Type type = Type.GENERAL;
    private boolean underMaintenance;
    private transient ArrayList<Admission> active = new ArrayList<>();

    private void readObject(java.io.ObjectInputStream input) throws java.io.IOException, ClassNotFoundException {
        input.defaultReadObject();
        active = new ArrayList<>();
    }

    public void addBeds(int count) {
        if (count < 1 || count > 1000 - capacity)
            throw new IllegalArgumentException("Add at least one bed without exceeding 1000 beds per room");
        capacity += count;
    }

    public String getTypeName() {
        return customType == null ? type.name() : customType;
    }

    public void setTypeName(String value) {
        String name = Checks.text(value, "Room type");
        if (name.equalsIgnoreCase(getTypeName())) return;
        if (!active.isEmpty()) throw new IllegalStateException("Room type cannot change while occupied");
        for (Type preset : Type.values()) {
            if (preset.name().equalsIgnoreCase(name)) {
                setType(preset);
                return;
            }
        }
        type = null;
        customType = name;
    }

    public Type getType() { return type; }
    public void setType(Type value) {
        if (!active.isEmpty()) throw new IllegalStateException("Room is occupied");
        type = Checks.required(value);
        customType = null;
    }

    public void setDailyCharge(BigDecimal rate) { dailyCharge = Checks.money(rate); }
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
