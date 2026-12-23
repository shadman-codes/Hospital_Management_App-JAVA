package management.records;

import java.util.*;
import storage.Checks;
import storage.StoreItem;
import people.*;
import exceptions.*;

public class Prescription extends StoreItem {
    private final Patient patient;
    private final Doctor doctor;
    private final String instructions;

    public Prescription(String id, Patient patient, Doctor doctor, String instructions) {
        super(id);
        this.patient = Checks.required(patient);
        this.doctor = Checks.required(doctor);
        this.instructions = Checks.text(instructions, "instructions");
    }

    public Patient getPatient() { return patient; }
    public Doctor getDoctor() { return doctor; }
    public String getInstructions() { return instructions; }

    private final ArrayList<PrescriptionItem> items = new ArrayList<>();

    public void addItem(PrescriptionItem item) {
        for (PrescriptionItem other : items) {
            if (other.getID().equals(item.getID())) throw new IllegalArgumentException("Duplicate item");
        }
        items.add(item);
    }

    public void removeItem(String itemId) {
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i).getID().equals(itemId)) {
                items.remove(i);
                return;
            }
        }
    }

    public List<PrescriptionItem> getItems() { return List.copyOf(items); }
    public int getItemCount() { return items.size(); }

    @Override
    public String getSummary() { return getID() + " - " + items.size() + " items"; }
}
