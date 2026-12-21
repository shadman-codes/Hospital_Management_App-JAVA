package services;

import management.*;
import management.billings.Bill;
import management.billings.Payment;
import management.records.MedicalRecord;
import management.records.Prescription;
import management.records.Appointment;
import management.records.EmploymentStatus;
import people.*;
import java.time.LocalDateTime;
import java.math.BigDecimal;
import java.util.*;
import exceptions.*;

public final class HospitalService {
    private final Hospital hospital;

    private final AuthService auth;

    public HospitalService(Hospital hospital, AuthService auth) {
        auth.requireHospital(hospital);
        this.auth = auth;
        this.hospital = Objects.requireNonNull(hospital);
    }

    private void requireRegistered(Person person) {
        if (hospital.findPerson(person.getID()) != person)
            throw new IllegalArgumentException("Register " + person.getID() + " first");
    }

    public Appointment bookAppointment(Patient patient, Doctor doctor, LocalDateTime start,
                                       int minutes, String reason) throws AppointmentConflictException {
        auth.requireDeskOrOwner(patient);
        requireRegistered(patient);
        requireRegistered(doctor);
        Appointment visit = new Appointment(UUID.randomUUID().toString(), patient, doctor, start, minutes, reason);
        waiting.remove(patient.getID());
        return visit;
    }

    public Admission admitPatient(Patient patient, Doctor doctor, Room room) throws RoomUnavailableException {
        auth.requireDesk();
        requireRegistered(patient);
        requireRegistered(doctor);
        if (hospital.getDepartments().stream().noneMatch(d -> d.findRoom(room.getID()) == room))
            throw new IllegalArgumentException("Room does not belong to this hospital");
        return new Admission(UUID.randomUUID().toString(), patient, doctor, room, LocalDateTime.now());
    }

    public Bill dischargeAndBill(Admission stay, BigDecimal extras) throws DuplicateIdException {
        auth.requireDesk();
        requireRegistered(stay.getPatient());
        requireRegistered(stay.getDoctor());
        String id = "B-" + stay.getID();
        if (hospital.findBill(id) != null) throw new DuplicateIdException("Stay already billed");
        BigDecimal checked = storage.Checks.money(extras);
        stay.discharge(LocalDateTime.now());
        Bill bill = new Bill(id, stay.getPatient(), stay.getConsultationRate(),
                stay.calculateRoomCharge(), checked);
        hospital.addBill(bill);
        for (Nurse nurse : hospital.getNurses()) nurse.removePatient(stay.getPatient());
        return bill;
    }

    public Bill completeAppointment(Appointment visit) throws DuplicateIdException {
        if (auth.user() != visit.getDoctor()) throw new IllegalStateException("Only the assigned doctor can complete a visit");
        requireRegistered(visit.getDoctor());
        requireRegistered(visit.getPatient());
        if (!visit.getDoctor().isActive()) throw new IllegalStateException("Doctor unavailable");
        String id = "B-" + visit.getID();
        if (hospital.findBill(id) != null) throw new DuplicateIdException("Visit already billed");
        Bill bill = new Bill(id, visit.getPatient(), visit.getConsultationRate(),
                BigDecimal.ZERO, BigDecimal.ZERO);
        visit.complete();
        hospital.addBill(bill);
        return bill;
    }

    public List<Admission> activeAdmissions() {
        auth.requireDesk();
        return hospital.getPatients().stream().flatMap(p -> p.getAdmissionHistory().stream())
                .filter(Admission::isActive).toList();
    }

    public void changeStaffStatus(Staff staff, EmploymentStatus status) {
        auth.requireAdministrator();
        requireRegistered(staff);
        if (status != EmploymentStatus.ACTIVE) {
            if (staff == auth.user() || staff.getID().equals("40001"))
                throw new IllegalArgumentException("Your account and the founding administrator must stay active");
            if (staff instanceof Doctor doctor &&
                    (doctor.getAppointments().stream().anyMatch(a -> a.getStatus() == Appointment.Status.SCHEDULED)
                    || activeAdmissions().stream().anyMatch(a -> a.getDoctor() == doctor)))
                throw new IllegalStateException("Close or cancel open visits and discharge assigned patients first");
            if (staff instanceof Nurse nurse && nurse.getPatientCount() > 0)
                throw new IllegalStateException("Remove patient assignments first");
        }
        staff.setStatus(status);
    }

    public void assignNurse(Nurse nurse, Patient patient) {
        auth.requireDesk();
        requireRegistered(nurse);
        requireRegistered(patient);
        if (!patient.isAdmitted()) throw new IllegalStateException("Patient is not admitted");
        nurse.assignPatient(patient);
    }

    private final ArrayList<String> waiting = new ArrayList<>();

    public void toggleWaiting(Patient patient) {
        auth.requireDesk();
        requireRegistered(patient);
        String id = patient.getID();
        if (!waiting.remove(id)) waiting.add(id);
    }

    public String waitingList() {
        auth.requireDesk();
        String result = "";
        for (int i = 0; i < waiting.size(); i++) {
            String id = waiting.get(i);
            result += (i + 1) + ". " + id + "  " + hospital.findPerson(id).getName() + "\n";
        }
        if (waiting.isEmpty()) return "No patients waiting";
        return result;
    }

    public String possibleDuplicate(Patient candidate) {
        auth.requireDesk();
        for (Patient other : hospital.getPatients()) {
            if (other != candidate && other.getName().toLowerCase().equals(candidate.getName().toLowerCase())
                    && other.getPhoneNumber().equals(candidate.getPhoneNumber())
                    && !other.getPhoneNumber().equals("")) return other.getID();
        }
        return "";
    }

    public ArrayList<Bill> billsFor(Patient patient) {
        auth.requireDeskOrOwner(patient);
        ArrayList<Bill> result = new ArrayList<>();
        for (Bill bill : hospital.getBills()) {
            if (bill.getPatient() == patient) result.add(bill);
        }
        return result;
    }

    public ArrayList<Patient> patientsFor(Doctor doctor) {
        if (auth.user() != doctor) throw new IllegalStateException("Only your own patients are available");
        ArrayList<Patient> result = new ArrayList<>();
        for (Appointment visit : doctor.getAppointments()) {
            if (visit.getStatus() != Appointment.Status.CANCELLED && !visit.getStart().isAfter(LocalDateTime.now())
                    && !result.contains(visit.getPatient())) result.add(visit.getPatient());
        }
        for (Patient patient : hospital.getPatients()) {
            for (Admission stay : patient.getAdmissionHistory()) {
                if (stay.getDoctor() == doctor && !result.contains(patient)) result.add(patient);
            }
        }
        return result;
    }

    public int freeBeds() {
        auth.requireDesk();
        int total = 0;
        for (Department department : hospital.getDepartments()) {
            for (Room room : department.getRooms()) total += room.getAvailableBeds();
        }
        return total;
    }

    public String reportText() {
        auth.requireAdministrator();
        return hospital.getName() + "\nPatients: " + hospital.getPatients().size()
                + "\nStaff: " + hospital.getStaffMembers().size()
                + "\nDepartments: " + hospital.getDepartments().size()
                + "\nActive admissions: " + activeAdmissions().size()
                + "\nAvailable beds: " + freeBeds() + "\nBills: " + hospital.getBills().size() + "\n";
    }

    public MedicalRecord recordFor(Patient patient) {
        requireRegistered(patient);
        Person user = auth.user();
        if (user == patient) return patient.getMedicalRecord();
        if (user instanceof Nurse && ((Nurse) user).getAssignedPatients().contains(patient))
            return patient.getMedicalRecord();
        if (user instanceof Doctor && patientsFor((Doctor) user).contains(patient))
            return patient.getMedicalRecord();
        throw new IllegalStateException("You cannot access that patient record");
    }

    public void pay(Bill bill, Payment payment) throws InvalidPaymentException {
        auth.requireDesk();
        if (hospital.findBill(bill.getID()) != bill) throw new IllegalArgumentException("Unknown bill");
        bill.addPayment(payment, auth.user().getID());
    }

    public void discount(Bill bill, BigDecimal amount) throws InvalidPaymentException {
        auth.requireDesk();
        if (hospital.findBill(bill.getID()) != bill) throw new IllegalArgumentException("Unknown bill");
        bill.applyDiscount(amount, auth.user().getID(), auth.user() instanceof Administrator);
    }

    public void cancel(Appointment appointment) {
        requireRegistered(appointment.getPatient());
        requireRegistered(appointment.getDoctor());
        auth.checkChange(appointment);
        appointment.cancel();
    }

    public void reschedule(Appointment appointment, LocalDateTime time) throws AppointmentConflictException {
        requireRegistered(appointment.getPatient());
        requireRegistered(appointment.getDoctor());
        auth.checkChange(appointment);
        appointment.reschedule(time);
    }

    public void addEntry(Patient patient, String kind, String value) {
        MedicalRecord record = recordFor(patient);
        if (auth.user() instanceof Nurse && kind.equals("Clinical note")) {
            record.addClinicalNote("[Nursing] " + value);
            return;
        }
        if (!(auth.user() instanceof Doctor)) throw new IllegalStateException("Doctor access required");
        if (kind.equals("Diagnosis")) record.addDiagnosis(value);
        else if (kind.equals("Allergy")) record.addAllergy(value);
        else if (kind.equals("Clinical note")) record.addClinicalNote(value);
        else throw new IllegalArgumentException("Choose an entry type");
    }

    public void prescribe(Patient patient, Prescription prescription) {
        if (auth.user() != prescription.getDoctor() || patient != prescription.getPatient())
            throw new IllegalStateException("Prescription does not match this doctor and patient");
        recordFor(patient).addPrescription(prescription);
    }

    public void removeAssignment(Nurse nurse, Patient patient) {
        auth.requireDesk();
        requireRegistered(nurse);
        requireRegistered(patient);
        nurse.removePatient(patient);
    }
}
