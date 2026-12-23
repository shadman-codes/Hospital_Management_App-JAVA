package people;

import java.util.*;
import storage.Checks;

public class Nurse extends Staff {
    private final String qualification;
    private final String registrationNumber;

    public Nurse(String id, String name, String qualification, String registrationNumber) {
        super(id, name);
        this.qualification = Checks.text(qualification, "qualification");
        this.registrationNumber = Checks.text(registrationNumber, "registrationNumber");
    }

    public String getQualification() { return qualification; }
    public String getRegistrationNumber() { return registrationNumber; }

    @Override
    public String getRole() { return "Nurse"; }

    private final ArrayList<Patient> assignedPatients = new ArrayList<>();

    public void assignPatient(Patient patient) {
        if (!isActive()) throw new IllegalStateException("Nurse is unavailable");
        for (Patient other : assignedPatients) {
            if (other.getID().equals(patient.getID()))
                throw new IllegalStateException("Patient already assigned");
        }
        assignedPatients.add(patient);
    }

    public void removePatient(Patient patient) {
        assignedPatients.remove(patient);
    }

    public List<Patient> getAssignedPatients() { return List.copyOf(assignedPatients); }
    public int getPatientCount() { return assignedPatients.size(); }
}
