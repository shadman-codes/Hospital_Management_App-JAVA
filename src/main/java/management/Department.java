package management;

import java.io.Serializable;
import java.util.*;
import interfaces.ID;
import storage.Checks;
import people.Doctor;

public class Department implements ID, Serializable {
    private final String id;
    private final String name;

    public Department(String id, String name) {
        this.id = Checks.text(id, "id");
        if (!hasNumericCode())
            throw new IllegalArgumentException("Enter a two-digit department ID from 00 to 99");
        this.name = Checks.text(name, "name");
    }

    boolean hasNumericCode() {
        if (id.length() != 2) return false;
        for (int i = 0; i < id.length(); i++) {
            if (id.charAt(i) < '0' || id.charAt(i) > '9') return false;
        }
        return true;
    }

    public String getID() { return id; }
    public String getName() { return name; }

    private final ArrayList<Room> rooms = new ArrayList<>();
    private Doctor head;

    public void assignHead(Doctor doctor) {
        if (doctor.getDepartment() != this || !doctor.isActive())
            throw new IllegalArgumentException("Choose an active doctor from this department");
        head = doctor;
    }

    public Doctor getHead() {
        if (head == null || !head.isActive() || head.getDepartment() != this) return null;
        return head;
    }

    public String headName() {
        Doctor doctor = getHead();
        return doctor == null ? "Unassigned" : doctor.getName();
    }

    public void addRoom(Room room) {
        for (Room other : getRooms()) {
            if (other.getRoomNumber().toLowerCase().equals(room.getRoomNumber().toLowerCase()))
                throw new IllegalArgumentException("Room number already used in this department");
        }
        if (findRoom(room.getID()) != null)
            throw new IllegalArgumentException("Duplicate room");
        rooms.add(room);
    }

    public void removeRoom(Room room) {
        if (!room.getActiveAdmissions().isEmpty())
            throw new IllegalStateException("Discharge all patients before deleting this room");
        if (!rooms.remove(room)) throw new IllegalArgumentException("Room not found");
    }

    public Room findRoom(String id) {
        for (Room room : rooms) {
            if (room.getID().equals(id)) return room;
        }
        return null;
    }
    public List<Room> getRooms() { return List.copyOf(rooms); }
    public List<Room> getAvailableRooms() {
        ArrayList<Room> available = new ArrayList<>();
        for (Room room : rooms) {
            if (room.isAvailable()) available.add(room);
        }
        return available;
    }
}
