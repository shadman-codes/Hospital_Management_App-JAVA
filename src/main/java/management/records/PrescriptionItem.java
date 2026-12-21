package management.records;

import java.io.Serializable;
import interfaces.ID;
import static storage.Checks.*;

public class PrescriptionItem implements ID, Serializable {
    private static final long serialVersionUID = 1L;
    private final String id;
    private final String medicineName;
    private final String dosage;
    private final String frequency;
    private final int durationDays;
    private final String instructions;

    public PrescriptionItem(String id, String medicineName, String dosage, String frequency, int durationDays, String instructions) {
        this.id = text(id, "id");
        this.medicineName = text(medicineName, "medicineName");
        this.dosage = text(dosage, "dosage");
        this.frequency = text(frequency, "frequency");
        this.durationDays = positive(durationDays);
        this.instructions = text(instructions, "instructions");
    }

    public String getID() { return id; }
    public String getMedicineName() { return medicineName; }
    public String getDosage() { return dosage; }
    public String getFrequency() { return frequency; }
    public int getDurationDays() { return durationDays; }
    public String getInstructions() { return instructions; }
}
