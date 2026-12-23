package management.records;

import java.io.Serializable;
import interfaces.ID;
import storage.Checks;

public class PrescriptionItem implements ID, Serializable {
    private final String id;
    private final String medicineName;
    private final String dosage;
    private final String frequency;
    private final int durationDays;
    private final String instructions;

    public PrescriptionItem(String id, String medicineName, String dosage, String frequency, int durationDays, String instructions) {
        this.id = Checks.text(id, "id");
        this.medicineName = Checks.text(medicineName, "medicineName");
        this.dosage = Checks.text(dosage, "dosage");
        this.frequency = Checks.text(frequency, "frequency");
        this.durationDays = Checks.positive(durationDays);
        this.instructions = Checks.text(instructions, "instructions");
    }

    public String getID() { return id; }
    public String getMedicineName() { return medicineName; }
    public String getDosage() { return dosage; }
    public String getFrequency() { return frequency; }
    public int getDurationDays() { return durationDays; }
    public String getInstructions() { return instructions; }
}
