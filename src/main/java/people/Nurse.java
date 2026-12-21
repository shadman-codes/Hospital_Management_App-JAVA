package people;

import java.util.*;
import static storage.Checks.*;

public class Nurse extends Staff {
    private static final long serialVersionUID = 1L;
    private final String qualification;
    private final String registrationNumber;

    public Nurse(String id, String name, String qualification, String registrationNumber) {
        super(id, name);
        this.qualification = text(qualification, "qualification");
        this.registrationNumber = text(registrationNumber, "registrationNumber");
    }

    public String getQualification() { return qualification; }
    public String getRegistrationNumber() { return registrationNumber; }

    @Override
    public String getRole() { return "Nurse"; }

    private final LinkedHashMap<String, Patient> assignedPatients = new LinkedHashMap<>();

    public void assignPatient(Patient patient) {
        if (!isActive()) throw new IllegalStateException("Nurse is unavailable");
        if (assignedPatients.putIfAbsent(patient.getID(), patient) != null)
            throw new IllegalStateException("Patient already assigned");
    }

    public void removePatient(Patient patient) {
        assignedPatients.remove(patient.getID(), patient);
    }

    public List<Patient> getAssignedPatients() { return List.copyOf(assignedPatients.values()); }
    public int getPatientCount() { return assignedPatients.size(); }
}
