package management;

import java.io.Serializable;
import java.util.*;
import interfaces.ID;
import static storage.Checks.*;
import people.Doctor;

public class Department implements ID, Serializable {
    private static final long serialVersionUID = 1L;
    private final String id;
    private final String name;

    public Department(String id, String name) {
        this.id = text(id, "id");
        this.name = text(name, "name");
    }

    public String getID() { return id; }
    public String getName() { return name; }

    private final LinkedHashMap<String, Room> rooms = new LinkedHashMap<>();
    private Doctor head;

    public void assignHead(Doctor doctor) {
        if (doctor.getDepartment() != this || !doctor.isActive())
            throw new IllegalArgumentException("Choose an active doctor from this department");
        head = doctor;
    }

    public Optional<Doctor> getHead() {
        return Optional.ofNullable(head).filter(d -> d.isActive() && d.getDepartment() == this);
    }

    public void addRoom(Room room) {
        for (Room other : getRooms()) {
            if (other.getRoomNumber().toLowerCase().equals(room.getRoomNumber().toLowerCase()))
                throw new IllegalArgumentException("Room number already used in this department");
        }
        if (rooms.putIfAbsent(room.getID(), room) != null)
            throw new IllegalArgumentException("Duplicate room");
    }

    public Room findRoom(String id) { return rooms.get(id); }
    public List<Room> getRooms() { return List.copyOf(rooms.values()); }
    public List<Room> getAvailableRooms() {
        return rooms.values().stream().filter(Room::isAvailable).toList();
    }
}
