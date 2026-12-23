package people;

import java.time.*;
import java.util.*;
import storage.Checks;
import management.Admission;
import management.records.Appointment;
import management.records.MedicalRecord;

public final class Patient extends Person {
    private String emergencyContact;
    private LocalDate dateOfBirth;
    private String bloodGroup = "Unknown";

    public Patient(String id, String name, String emergencyContact) {
        super(id, name);
        this.emergencyContact = Checks.text(emergencyContact, "emergencyContact");
    }

    public LocalDate getDateOfBirth() { return dateOfBirth; }
    public String getBloodGroup() { return bloodGroup; }

    public int getAge() {
        return dateOfBirth == null ? -1 : Period.between(dateOfBirth, LocalDate.now()).getYears();
    }

    public void setDateOfBirth(LocalDate date) {
        if (date == null || date.isAfter(LocalDate.now()))
            throw new IllegalArgumentException("Invalid birth date");
        dateOfBirth = date;
    }

    public void setBloodGroup(String group) {
        if (!List.of("A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-", "Unknown").contains(group))
            throw new IllegalArgumentException("Invalid blood group");
        bloodGroup = group;
    }

    public String getEmergencyContact() { return emergencyContact; }

    @Override
    public String getRole() { return "Patient"; }

    private final ArrayList<Appointment> appointments = new ArrayList<>();

    public List<Appointment> getAppointments() { return List.copyOf(appointments); }

    public void addAppointment(Appointment appointment) {
        if (appointment.getPatient() != this || appointments.contains(appointment))
            throw new IllegalArgumentException("Incorrect or duplicate appointment");
        appointments.add(appointment);
    }

    private final LocalDate registrationDate = LocalDate.now();
    private final MedicalRecord medicalRecord = new MedicalRecord("MR-" + getID(), this);
    private final ArrayList<Admission> admissions = new ArrayList<>();

    public LocalDate getRegistrationDate() { return registrationDate; }
    public MedicalRecord getMedicalRecord() { return medicalRecord; }
    public void updateEmergencyContact(String contact) { emergencyContact = Checks.text(contact, "contact"); }

    public void addAdmission(Admission admission) {
        if (admission.getPatient() != this || !admission.isActive() || isAdmitted())
            throw new IllegalStateException("Invalid admission");
        admissions.add(admission);
    }

    public boolean isAdmitted() {
        for (Admission stay : admissions) {
            if (stay.isActive()) return true;
        }
        return false;
    }
    public List<Admission> getAdmissionHistory() { return List.copyOf(admissions); }
}
