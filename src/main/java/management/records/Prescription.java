package management.records;

import java.util.*;
import static storage.Checks.*;
import storage.StoreItem;
import people.*;
import exceptions.*;

public class Prescription extends StoreItem {
    private static final long serialVersionUID = 1L;
    private final Patient patient;
    private final Doctor doctor;
    private final String instructions;

    public Prescription(String id, Patient patient, Doctor doctor, String instructions) {
        super(id);
        this.patient = Objects.requireNonNull(patient);
        this.doctor = Objects.requireNonNull(doctor);
        this.instructions = text(instructions, "instructions");
    }

    public Patient getPatient() { return patient; }
    public Doctor getDoctor() { return doctor; }
    public String getInstructions() { return instructions; }

    private final LinkedHashMap<String, PrescriptionItem> items = new LinkedHashMap<>();

    public void addItem(PrescriptionItem item) {
        if (items.putIfAbsent(item.getID(), item) != null)
            throw new IllegalArgumentException("Duplicate item");
    }

    public void removeItem(String itemId) { items.remove(itemId); }
    public List<PrescriptionItem> getItems() { return List.copyOf(items.values()); }
    public int getItemCount() { return items.size(); }

    @Override
    public String getSummary() { return getID() + " - " + items.size() + " items"; }
}
