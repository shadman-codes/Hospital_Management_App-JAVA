package management.records;

import java.time.*;
import java.util.*;
import storage.Checks;
import storage.StoreItem;
import people.*;
import exceptions.*;

public final class MedicalRecord extends StoreItem {
    private final Patient patient;

    public MedicalRecord(String id, Patient patient) {
        super(id);
        this.patient = Checks.required(patient);
    }

    public Patient getPatient() { return patient; }

    private final ArrayList<String> notes = new ArrayList<>();
    private final ArrayList<String> allergies = new ArrayList<>();
    private final ArrayList<String> diagnoses = new ArrayList<>();
    private final ArrayList<Prescription> prescriptions = new ArrayList<>();
    private LocalDateTime lastUpdated = getCreatedAt();

    private void append(List<String> entries, String value) {
        entries.add(Checks.text(value, "entry"));
        lastUpdated = LocalDateTime.now();
    }

    public void addClinicalNote(String note) { append(notes, note); }
    public void addDiagnosis(String diagnosis) { append(diagnoses, diagnosis); }
    public void addAllergy(String allergy) { append(allergies, allergy); }
    public List<String> getClinicalNotes() { return List.copyOf(notes); }
    public List<String> getDiagnoses() { return List.copyOf(diagnoses); }
    public List<String> getAllergies() { return List.copyOf(allergies); }
    public LocalDateTime getLastUpdated() { return lastUpdated; }

    public void addPrescription(Prescription rx) {
        if (rx.getPatient() != patient) throw new IllegalArgumentException("Wrong patient");
        for (Prescription other : prescriptions) {
            if (other.getID().equals(rx.getID())) throw new IllegalArgumentException("Duplicate prescription");
        }
        prescriptions.add(rx);
        lastUpdated = LocalDateTime.now();
    }

    public List<Prescription> getPrescriptions() { return List.copyOf(prescriptions); }

    @Override
    public String getSummary() { return getID() + " - " + prescriptions.size() + " prescriptions"; }
}
