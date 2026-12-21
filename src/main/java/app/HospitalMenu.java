package app;

import exceptions.HospitalException;
import login.FileSave;
import management.*;
import management.billings.*;
import management.records.*;
import people.*;
import services.HospitalService;
import services.AuthService;
import login.AccountRequest;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import java.util.function.Function;

final class HospitalMenu {
    private final Hospital hospital;
    private final FileSave file;
    private final ConsoleInput input;
    private final HospitalService service;
    private final AuthService auth;

    HospitalMenu(Hospital hospital, FileSave file, ConsoleInput input) {
        this.hospital = hospital;
        this.file = file;
        this.input = input;
        auth = new AuthService(hospital);
        service = new HospitalService(hospital, auth);
    }

    static int accountChoice(ConsoleInput input) {
        System.out.println("\n1. Login\n2. Patient sign up\n3. Request staff account\n4. Request administrator access"
                + "\n5. Request status\n6. Forgot user ID\n7. Forgot password\n0. Exit");
        return input.number("Choice: ", 0, 7);
    }

    void run() throws IOException {
        System.out.println("\n" + hospital.getName());
        while (true) {
            try {
                int option = accountChoice(input);
                if (option == 0) return;
                if (option != 1) {
                    if (hospital.needsHospital() && option < 5)
                        System.out.println("The first administrator must sign in and add the hospital.");
                    else accountMenu(option);
                    continue;
                }
                String id = input.text("ID: ");
                char[] password = input.password("Password: ");
                Person person;
                try {
                    person = auth.signIn(id, password);
                } finally {
                    Arrays.fill(password, '\0');
                }
                System.out.println("Welcome, " + person.getName());
                try {
                    if (hospital.needsHospital()) {
                        String name = input.line("Add hospital - hospital name (blank to sign out): ");
                        if (name.isEmpty()) continue;
                        hospital.addHospital(auth, name);
                        saved("Hospital added: " + hospital.getName());
                    }
                    session(person);
                } finally {
                    auth.signOut();
                }
            } catch (HospitalException | IllegalArgumentException | IllegalStateException | DateTimeException e) {
                error(e);
            }
        }
    }

    private void session(Person person) throws IOException {
        while (true) {
            System.out.println("\n" + person.getRole() + " menu");
            if (person instanceof Administrator) {
                System.out.println("""
                        1. Hospital administration
                        2. Reception and billing
                        """);
            } else if (person instanceof Receptionist) {
                System.out.println("1. Reception and billing");
            } else if (person instanceof Doctor) {
                System.out.println("""
                        1. My appointments
                        2. Complete appointment
                        3. My patients and medical records
                        4. Record diagnosis, allergy or note
                        5. Record prescription
                        """);
            } else if (person instanceof Nurse) {
                System.out.println("""
                        1. Assigned patients
                        2. View assigned patient's record
                        3. Add nursing note
                        """);
            } else if (person instanceof Patient) {
                System.out.println("""
                        1. Browse doctors
                        2. Book appointment
                        3. My appointments
                        4. Reschedule appointment
                        5. Cancel appointment
                        6. My admissions
                        7. My medical record
                        8. My bills and payments
                        """);
            }
            System.out.println("90. My profile\n91. Update contact details\n92. Change password\n0. Logout");

            try {
                int choice = input.number("Choice: ", 0, 92);
                if (choice == 0) return;
                if (choice == 90) showProfile(person);
                else if (choice == 91) {
                    editContact(person);
                    saved("Profile updated");
                } else if (choice == 92) changePassword(person);
                else if (person instanceof Administrator) {
                    if (choice == 1) adminMenu(person);
                    else if (choice == 2) deskMenu(person);
                    else invalidChoice();
                } else if (person instanceof Receptionist) {
                    if (choice == 1) deskMenu(person);
                    else invalidChoice();
                } else if (person instanceof Doctor doctor) doctorMenu(doctor, choice);
                else if (person instanceof Nurse nurse) nurseMenu(nurse, choice);
                else if (person instanceof Patient patient) patientMenu(patient, choice);
            } catch (HospitalException | IllegalArgumentException | IllegalStateException | DateTimeException e) {
                error(e);
            }
        }
    }

    private void adminMenu(Person person) throws IOException {
        while (true) {
            System.out.println("""
                    \nHospital administration
                    1. Add department
                    2. Add room
                    3. Register staff
                    4. View staff
                    5. Update staff department, shift or salary
                    6. Change employment status
                    7. Assign department head
                    8. View departments and rooms
                    9. Update room charge or maintenance status
                    10. Change doctor's consultation fee
                    11. Reset a user's forgotten password
                    12. Hospital report
                    13. Change my administrator name
                    14. Export summary to text
                    15. Review account requests
                    0. Back
                    """);
            try {
                int choice = input.number("Choice: ", 0, 15);
                switch (choice) {
                    case 0 -> { return; }
                    case 1 -> addDepartment();
                    case 2 -> addRoom();
                    case 3 -> registerStaff();
                    case 4 -> showStaff();
                    case 5 -> updateStaff();
                    case 6 -> changeStaffStatus();
                    case 7 -> assignHead();
                    case 8 -> showDepartments();
                    case 9 -> updateRoom();
                    case 10 -> changeFee();
                    case 11 -> resetForgottenPassword();
                    case 12 -> report();
                    case 15 -> reviewRequest();
                    case 13 -> {
                        person.setName(input.text("Administrator name: "));
                        saved("Name updated");
                    }
                    case 14 -> {
                        try {
                            System.out.println(file.writeReport(service.reportText(), false));
                        } catch (IOException e) {
                            System.out.println("Could not export summary: " + e.getMessage());
                        }
                    }
                }
            } catch (HospitalException | IllegalArgumentException | IllegalStateException | DateTimeException e) {
                error(e);
            }
        }
    }

    private void deskMenu(Person person) throws IOException {
        while (true) {
            System.out.println("""
                    \nReception and billing
                    1. Register patient
                    2. Search or view patient
                    3. View doctors
                    4. Book appointment
                    5. View appointments
                    6. Reschedule appointment
                    7. Cancel appointment
                    8. View rooms
                    9. Admit patient
                    10. View active admissions
                    11. Discharge patient and create bill
                    12. Assign nurse to admitted patient
                    13. Remove nurse assignment
                    14. View patient bills
                    15. Record payment
                    16. Apply bill discount
                    17. Add/remove waiting patient (until exit)
                    18. Show waiting list
                    0. Back
                    """);
            try {
                int choice = input.number("Choice: ", 0, 18);
                switch (choice) {
                    case 0 -> { return; }
                    case 1 -> registerPatient();
                    case 2 -> showProfile(selectPatient());
                    case 3 -> showDoctors();
                    case 4 -> bookAppointment(selectPatient());
                    case 5 -> showAppointments(selectPatient().getAppointments());
                    case 6 -> reschedule(selectPatient());
                    case 7 -> cancelAppointment(selectPatient());
                    case 8 -> showDepartments();
                    case 9 -> admitPatient();
                    case 10 -> showAdmissions(service.activeAdmissions());
                    case 11 -> dischargePatient();
                    case 12 -> assignNurse();
                    case 13 -> removeNurseAssignment();
                    case 14 -> showBills(selectPatient());
                    case 15 -> recordPayment(person);
                    case 16 -> applyDiscount(person);
                    case 17 -> {
                        service.toggleWaiting(selectPatient());
                        System.out.println(service.waitingList());
                    }
                    case 18 -> System.out.println(service.waitingList());
                }
            } catch (HospitalException | IllegalArgumentException | IllegalStateException | DateTimeException e) {
                error(e);
            }
        }
    }

    private void doctorMenu(Doctor doctor, int choice) throws HospitalException, IOException {
        switch (choice) {
            case 1 -> showAppointments(doctor.getAppointments());
            case 2 -> {
                Appointment visit = choose("Open appointments", scheduled(doctor.getAppointments()), this::appointmentLabel);
                Bill bill = service.completeAppointment(visit);
                saved("Visit completed. Consultation bill created");
                showBill(bill);
            }
            case 3 -> showRecord(selectDoctorPatient(doctor));
            case 4 -> {
                Patient patient = selectDoctorPatient(doctor);
                int type = input.number("1. Diagnosis  2. Allergy  3. Clinical note: ", 1, 3);
                String entry = authorEntry(doctor, input.text("Record entry: "));
                String kind = "Clinical note";
                if (type == 1) kind = "Diagnosis";
                if (type == 2) kind = "Allergy";
                service.addEntry(patient, kind, entry);
                saved("Medical record updated");
            }
            case 5 -> recordPrescription(doctor);
            default -> invalidChoice();
        }
    }

    private void nurseMenu(Nurse nurse, int choice) throws IOException {
        switch (choice) {
            case 1 -> printList(nurse.getAssignedPatients(), this::patientLabel);
            case 2 -> showRecord(choose("Assigned patients", nurse.getAssignedPatients(), this::patientLabel));
            case 3 -> {
                Patient patient = choose("Assigned patients", nurse.getAssignedPatients(), this::patientLabel);
                service.addEntry(patient, "Clinical note", authorEntry(nurse, input.text("Nursing note: ")));
                saved("Nursing note recorded");
            }
            default -> invalidChoice();
        }
    }

    private void patientMenu(Patient patient, int choice) throws HospitalException, IOException {
        switch (choice) {
            case 1 -> showDoctors();
            case 2 -> bookAppointment(patient);
            case 3 -> showAppointments(patient.getAppointments());
            case 4 -> {
                Appointment visit = choose("Upcoming appointments", patient.getAppointments().stream()
                        .filter(Appointment::isUpcoming).toList(), this::appointmentLabel);
                service.reschedule(visit, input.dateTime());
                saved("Appointment rescheduled");
            }
            case 5 -> {
                Appointment visit = choose("Upcoming appointments", patient.getAppointments().stream()
                        .filter(Appointment::isUpcoming).toList(), this::appointmentLabel);
                service.cancel(visit);
                saved("Appointment cancelled");
            }
            case 6 -> showAdmissions(patient.getAdmissionHistory());
            case 7 -> showRecord(patient);
            case 8 -> showBills(patient);
            default -> invalidChoice();
        }
    }

    private void addDepartment() throws HospitalException, IOException {
        Department department = new Department(input.text("Department ID: "), input.text("Department name: "));
        hospital.addDepartment(department);
        saved("Department added");
    }

    private void addRoom() throws IOException {
        Department department = selectDepartment();
        String id = input.text("Room ID: ");
        for (Department other : hospital.getDepartments()) {
            if (other.findRoom(id) != null) throw new IllegalArgumentException("Room ID already exists");
        }
        Room room = new Room(id, input.text("Room number: "), input.number("Number of beds: ", 1, 1000),
                input.money("Daily room rate (BDT): "));
        room.setType(input.chooseEnum("Room types", Room.Type.values()));
        department.addRoom(room);
        saved("Room added");
    }

    private void registerStaff() throws HospitalException, IOException {
        if (hospital.getDepartments().isEmpty()) throw new IllegalStateException("Add a department first");
        int role = input.number("1. Doctor  2. Nurse  3. Receptionist: ", 1, 3);
        String name = input.text("Name: ");
        Staff staff;
        if (role == 1) {
            staff = new Doctor(hospital.nextID(Doctor.class), name, input.text("Specialization: "),
                    input.money("Consultation fee (BDT): "));
        } else if (role == 2) {
            staff = new Nurse(hospital.nextID(Nurse.class), name, input.text("Qualification: "),
                    input.text("Registration number: "));
        } else {
            staff = new Receptionist(hospital.nextID(Receptionist.class), name, input.text("Desk number: "));
        }
        staff.setDepartment(selectDepartment());
        staff.setShift(input.text("Shift: "));
        staff.updateSalary(input.money("Salary (BDT): "));
        editContact(staff);
        register(staff);
    }

    private void registerPatient() throws HospitalException, IOException {
        Patient patient = new Patient(hospital.nextID(Patient.class), input.text("Name: "),
                input.text("Emergency contact: "));
        patient.setDateOfBirth(input.date("Date of birth (yyyy-MM-dd): "));
        patient.setBloodGroup(input.text("Blood group (A+, A-, B+, B-, AB+, AB-, O+, O-, Unknown): "));
        editContact(patient);
        register(patient);
    }

    private void register(Person person) throws HospitalException, IOException {
        char[] password = input.newPassword();
        try {
            auth.register(person, password);
        } finally {
            Arrays.fill(password, '\0');
        }
        saved("Registered successfully. Login ID: " + person.getID());
    }

    private void changePassword(Person person) throws HospitalException, IOException {
        char[] current = input.password("Current password: ");
        try {
            char[] replacement = input.newPassword();
            try {
                hospital.resetPassword(person.getID(), current, replacement);
            } finally {
                Arrays.fill(replacement, '\0');
            }
        } finally {
            Arrays.fill(current, '\0');
        }
        saved("Password changed");
    }

    private void resetForgottenPassword() throws HospitalException, IOException {
        String id = input.text("Account ID: ");
        if (hospital.findPerson(id) == auth.user())
            throw new IllegalArgumentException("Use Change password for your own account");
        if (hospital.findPerson(id) == null) throw new IllegalArgumentException("Account not found");
        char[] replacement = input.newPassword();
        try {
            if (input.number("Verified identity in person? 1 Yes, 0 Cancel: ", 0, 1) == 0) return;
            auth.resetOther(id, input.password("Your administrator password: "), replacement);
        } finally {
            Arrays.fill(replacement, '\0');
        }
        saved("Password reset");
    }

    private void showStaff() {
        printList(hospital.getStaffMembers(), s -> s + " | " + s.getStatus()
                + " | " + departmentName(s) + " | BDT " + s.getSalary() + " | " + s.getShift());
    }

    private void updateStaff() throws IOException {
        Staff staff = selectStaff();
        Department department = selectDepartment();
        String shift = input.text("Shift: ");
        BigDecimal salary = input.money("Salary (BDT): ");
        staff.setDepartment(department);
        staff.setShift(shift);
        staff.updateSalary(salary);
        saved("Staff details updated");
    }

    private void changeStaffStatus() throws IOException {
        ArrayList<Staff> choices = new ArrayList<>();
        for (Staff member : hospital.getStaffMembers()) {
            if (member != auth.user() && !member.getID().equals("40001")) choices.add(member);
        }
        Staff staff = choose("Staff", choices, Person::toString);
        service.changeStaffStatus(staff, input.chooseEnum("Employment status", EmploymentStatus.values()));
        saved("Employment status changed");
    }

    private void assignHead() throws IOException {
        Department department = selectDepartment();
        Doctor doctor = choose("Department doctors", hospital.getDoctors().stream()
                .filter(d -> d.isActive() && d.getDepartment() == department).toList(), this::doctorLabel);
        department.assignHead(doctor);
        saved("Department head assigned");
    }

    private void updateRoom() throws IOException {
        Room room = selectRoom(false);
        int option = input.number("1. Daily charge  2. Maintenance status: ", 1, 2);
        if (option == 1) room.setDailyCharge(input.money("New daily rate (BDT): "));
        else room.setUnderMaintenance(input.number("1. Under maintenance  2. Available: ", 1, 2) == 1);
        saved("Room updated");
    }

    private void changeFee() throws IOException {
        Doctor doctor = choose("Doctors", hospital.getDoctors(), this::doctorLabel);
        doctor.setConsultationFee(input.money("New consultation fee (BDT): "));
        saved("Fee updated");
    }

    private void showDepartments() {
        if (hospital.getDepartments().isEmpty()) System.out.println("No departments");
        for (Department department : hospital.getDepartments()) {
            System.out.println(department.getID() + " | " + department.getName() + " | Head: "
                    + department.getHead().map(Doctor::getName).orElse("Unassigned"));
            printList(department.getRooms(), this::roomLabel);
        }
    }

    private void showDoctors() {
        printList(hospital.getDoctors().stream().filter(Doctor::isActive).toList(), this::doctorLabel);
    }

    private void bookAppointment(Patient patient) throws HospitalException, IOException {
        Doctor doctor = choose("Available doctors", hospital.getDoctors().stream()
                .filter(Doctor::isActive).toList(), this::doctorLabel);
        LocalDateTime time = input.dateTime();
        int minutes = input.number("Duration in minutes: ", 5, 240);
        Appointment appointment = service.bookAppointment(patient, doctor, time, minutes, input.text("Reason: "));
        saved("Appointment booked");
        System.out.println(appointmentLabel(appointment));
    }

    private List<Appointment> scheduled(List<Appointment> appointments) {
        return appointments.stream().filter(a -> a.getStatus() == Appointment.Status.SCHEDULED).toList();
    }

    private void reschedule(Patient patient) throws HospitalException, IOException {
        Appointment appointment = choose("Open appointments", scheduled(patient.getAppointments()), this::appointmentLabel);
        service.reschedule(appointment, input.dateTime());
        saved("Appointment rescheduled");
    }

    private void cancelAppointment(Patient patient) throws IOException {
        Appointment appointment = choose("Open appointments", scheduled(patient.getAppointments()), this::appointmentLabel);
        service.cancel(appointment);
        saved("Appointment cancelled");
    }

    private void showAppointments(List<Appointment> appointments) {
        printList(appointments, this::appointmentLabel);
    }

    private void admitPatient() throws HospitalException, IOException {
        Patient patient = selectPatient();
        Doctor doctor = choose("Active doctors", hospital.getDoctors().stream().filter(Doctor::isActive).toList(),
                this::doctorLabel);
        Room room = selectRoom(true);
        Admission admission = service.admitPatient(patient, doctor, room);
        saved("Patient admitted");
        System.out.println(admissionLabel(admission));
    }

    private void showAdmissions(List<Admission> admissions) {
        printList(admissions, this::admissionLabel);
    }

    private void dischargePatient() throws HospitalException, IOException {
        Admission stay = choose("Active admissions", service.activeAdmissions(), this::admissionLabel);
        Bill bill = service.dischargeAndBill(stay, input.money("Other charges (BDT): "));
        saved("Patient discharged and bill created");
        showBill(bill);
    }

    private void assignNurse() throws IOException {
        Admission stay = choose("Active admissions", service.activeAdmissions(), this::admissionLabel);
        Nurse nurse = choose("Available nurses", hospital.getNurses().stream().filter(Nurse::isActive).toList(),
                n -> n + " | Assigned patients: " + n.getPatientCount());
        service.assignNurse(nurse, stay.getPatient());
        saved("Nurse assigned");
    }

    private void removeNurseAssignment() throws IOException {
        Nurse nurse = choose("Nurses", hospital.getNurses(), Person::toString);
        Patient patient = choose("Assigned patients", nurse.getAssignedPatients(), this::patientLabel);
        service.removeAssignment(nurse, patient);
        saved("Assignment removed");
    }

    private List<Bill> billsFor(Patient patient) {
        return service.billsFor(patient);
    }

    private void showBills(Patient patient) {
        List<Bill> bills = billsFor(patient);
        if (bills.isEmpty()) System.out.println("No bills");
        else bills.forEach(this::showBill);
    }

    private void showBill(Bill bill) {
        System.out.println("\n" + bill.getID() + " | " + bill.getPatient().getName() + " | " + bill.statusLabel());
        System.out.println("Consultation: BDT " + bill.getConsultationCharge());
        System.out.println("Room: BDT " + bill.getRoomCharge());
        System.out.println("Other charges: BDT " + bill.getOtherCharges());
        System.out.println("Discount: BDT " + bill.getDiscount());
        System.out.println("Total: BDT " + bill.calculateTotal() + " | Paid: BDT " + bill.calculatePaidAmount()
                + " | Due: BDT " + bill.calculateDueAmount());
        for (Payment payment : bill.getPayments())
            System.out.println("Payment " + payment.getPaymentDate() + " | " + payment.getReceiptSummary());
    }

    private Bill chooseBill() {
        return choose("Patient bills", billsFor(selectPatient()), b -> b.getID() + " | " + b.statusLabel()
                + " | Due BDT " + b.calculateDueAmount());
    }

    private void recordPayment(Person person) throws HospitalException, IOException {
        Bill bill = chooseBill();
        BigDecimal amount = input.money("Received amount (BDT): ");
        Payment.Method method = input.chooseEnum("Payment methods", Payment.Method.values());
        Payment payment = new Payment(UUID.randomUUID().toString(), bill.getID(), amount, method);
        service.pay(bill, payment);
        saved("Payment recorded");
        System.out.print(bill.changeHistory());
        System.out.println(payment.getReceiptSummary());
        showBill(bill);
    }

    private void applyDiscount(Person person) throws HospitalException, IOException {
        Bill bill = chooseBill();
        service.discount(bill, input.money("New total discount (BDT): "));
        saved("Discount updated");
        System.out.print(bill.changeHistory());
        showBill(bill);
    }

    private void showRecord(Patient patient) {
        MedicalRecord record = service.recordFor(patient);
        System.out.println("\nMedical record - " + patientLabel(patient));
        System.out.println("Last updated: " + record.getLastUpdated());
        System.out.println("Allergies");
        printList(record.getAllergies(), s -> s);
        System.out.println("Diagnoses");
        printList(record.getDiagnoses(), s -> s);
        System.out.println("Clinical notes");
        printList(record.getClinicalNotes(), s -> s);
        System.out.println("Prescriptions");
        if (record.getPrescriptions().isEmpty()) System.out.println("No prescriptions");
        for (Prescription rx : record.getPrescriptions()) {
            System.out.println(rx.getCreatedAt() + " | " + rx.getDoctor().getName() + " | " + rx.getInstructions());
            for (PrescriptionItem item : rx.getItems()) {
                System.out.println(item.getMedicineName() + " | " + item.getDosage()
                        + " | " + item.getFrequency() + " | " + item.getDurationDays() + " days | "
                        + item.getInstructions());
            }
        }
    }

    private void recordPrescription(Doctor doctor) throws IOException {
        Patient patient = selectDoctorPatient(doctor);
        System.out.println("Recorded allergies: " + service.recordFor(patient).getAllergies());
        Prescription rx = new Prescription(UUID.randomUUID().toString(), patient, doctor,
                input.text("Record instructions: "));
        int count = input.number("Number of items: ", 1, 50);
        for (int i = 1; i <= count; i++) {
            rx.addItem(new PrescriptionItem(String.valueOf(i), input.text("Item name: "),
                    input.text("Recorded dosage: "), input.text("Recorded frequency: "),
                    input.number("Recorded duration in days: ", 1, 3650), input.text("Item instructions: ")));
        }
        service.prescribe(patient, rx);
        saved("Prescription record saved");
    }

    private Patient selectDoctorPatient(Doctor doctor) {
        return choose("Patients linked to your visits", service.patientsFor(doctor), this::patientLabel);
    }

    private void editContact(Person person) {
        String phone = Person.checkedPhone(input.text("Phone: "));
        String address = input.text("Address: ");
        String email = Person.checkedEmail(input.text("Email: "));
        person.setPhoneNumber(phone);
        person.setAddress(address);
        person.setEmail(email);
    }

    private void showProfile(Person person) {
        System.out.println(person);
        System.out.println("Phone: " + person.getPhoneNumber() + " | Email: " + person.getEmail());
        System.out.println("Address: " + person.getAddress());
        if (person instanceof Patient patient) {
            System.out.println("Age: " + patient.getAge() + " | Blood group: " + patient.getBloodGroup()
                    + " | Emergency contact: " + patient.getEmergencyContact());
            System.out.println("Registered: " + patient.getRegistrationDate() + " | Admitted: " + patient.isAdmitted());
        }
        if (person instanceof Staff staff) {
            System.out.println("Department: " + departmentName(staff) + " | Shift: " + staff.getShift()
                    + " | Status: " + staff.getStatus() + " | Salary: BDT " + staff.getSalary());
        }
    }

    private void report() {
        System.out.println("Patients: " + hospital.getPatients().size());
        System.out.println("Staff: " + hospital.getStaffMembers().size());
        System.out.println("Departments: " + hospital.getDepartments().size());
        System.out.println("Active admissions: " + service.activeAdmissions().size());
        BigDecimal received = BigDecimal.ZERO;
        BigDecimal due = BigDecimal.ZERO;
        for (Bill bill : hospital.getBills()) {
            received = received.add(bill.calculatePaidAmount());
            due = due.add(bill.calculateDueAmount());
        }
        System.out.println("Bills: " + hospital.getBills().size());
        System.out.println("Payments recorded: BDT " + received + " | Outstanding: BDT " + due);
    }

    private Patient selectPatient() {
        String query = input.line("Search by ID, name or phone (blank for all): ").toLowerCase(Locale.ROOT);
        ArrayList<Patient> matches = new ArrayList<>();
        for (Patient patient : hospital.getPatients()) {
            if (patient.getID().contains(query) || patient.getName().toLowerCase(Locale.ROOT).contains(query)
                    || patient.getPhoneNumber().contains(query)) matches.add(patient);
        }
        return choose("Patients", matches, this::patientLabel);
    }

    private Staff selectStaff() {
        return choose("Staff", hospital.getStaffMembers().stream()
                .filter(s -> !(s instanceof Administrator)).toList(), Person::toString);
    }

    private Department selectDepartment() {
        return choose("Departments", hospital.getDepartments(), d -> d.getID() + " | " + d.getName());
    }

    private Room selectRoom(boolean availableOnly) {
        Department department = selectDepartment();
        return choose("Rooms", availableOnly ? department.getAvailableRooms() : department.getRooms(), this::roomLabel);
    }

    private String departmentName(Staff staff) {
        return staff.getDepartment() == null ? "Unassigned" : staff.getDepartment().getName();
    }

    private String patientLabel(Patient patient) {
        return patient.getID() + " | " + patient.getName() + (patient.isAdmitted() ? " | Admitted" : "");
    }

    private String doctorLabel(Doctor doctor) {
        return doctor.getID() + " | " + doctor.getName() + " | " + doctor.getSpecialization()
                + " | " + departmentName(doctor) + " | BDT " + doctor.getConsultationFee();
    }

    private String roomLabel(Room room) {
        return room.getID() + " | " + room.getRoomNumber() + " | " + room.getType() + " | "
                + room.getAvailableBeds() + "/" + room.getCapacity() + " beds | BDT " + room.getDailyCharge()
                + (room.isUnderMaintenance() ? " | Maintenance" : "");
    }

    private String appointmentLabel(Appointment visit) {
        return visit.getStart() + " | " + visit.getPatient().getName() + " | " + visit.getDoctor().getName()
                + " | " + visit.getDurationMinutes() + " min | " + visit.getStatus() + " | " + visit.getReason();
    }

    private String admissionLabel(Admission admission) {
        return admission.getPatient().getName() + " | Room " + admission.getRoom().getRoomNumber() + " | "
                + admission.getDoctor().getName() + " | In: " + admission.getAdmissionDate() + " | "
                + (admission.isActive() ? "ADMITTED" : "Out: " + admission.getDischargeDate());
    }

    private String authorEntry(Person author, String entry) {
        return LocalDateTime.now().withNano(0) + " | " + author.getName() + " (" + author.getID() + ") | " + entry;
    }

    private <T> T choose(String title, List<T> items, Function<T, String> label) {
        return input.choose(title, items, label);
    }

    private <T> void printList(List<T> items, Function<T, String> label) {
        if (items.isEmpty()) System.out.println("No entries");
        else for (T item : items) System.out.println(label.apply(item));
    }

    private void saved(String message) throws IOException {
        file.save(hospital);
        System.out.println(message);
    }

    private void error(Exception e) {
        if (e instanceof NumberFormatException) System.out.println("Error: Enter a valid whole number.");
        else if (e instanceof DateTimeException) System.out.println("Error: Use a real date (yyyy-MM-dd) and, for visits, a time (HH:mm).");
        else System.out.println("Error: " + e.getMessage());
    }

    private void invalidChoice() {
        throw new IllegalArgumentException("Choose an option shown in the menu");
    }

    private void accountMenu(int option) throws HospitalException, IOException {
        if (option == 2) registerPatient();
        else if (option == 3 || option == 4) {
            String role = "Administrator";
            if (option == 3) {
                int choice = input.number("1 Doctor, 2 Nurse, 3 Receptionist, 0 Back: ", 0, 3);
                if (choice == 0) return;
                if (choice == 1) role = "Doctor";
                else if (choice == 2) role = "Nurse";
                else role = "Receptionist";
            }
            String name = input.text("Full name: ");
            String phone = input.text("Phone: ");
            String email = input.text("Email: ");
            String address = input.text("Address: ");
            String detail = "";
            String number = "";
            if (role.equals("Doctor")) detail = input.text("Specialization: ");
            if (role.equals("Nurse")) {
                detail = input.text("Qualification: ");
                number = input.text("Registration number: ");
            }
            String request = auth.request(role, name, phone, email, address, detail, number, input.newPassword());
            saved("Pending review. Keep your request ID: " + request);
        } else if (option == 5) {
            System.out.println(auth.requestStatus(input.text("Request ID: "), input.password("Password: ")));
        } else if (option == 6) {
            System.out.println("Your ID: " + auth.recoverID(input.text("Unique registered email: "), input.password("Password: ")));
        } else {
            System.out.println("Ask another administrator to verify your identity in person and reset your password. "
                    + "A sole administrator without another authorized reviewer cannot reset it.");
        }
    }

    private void reviewRequest() throws HospitalException, IOException {
        ArrayList<AccountRequest> pending = auth.pending();
        for (AccountRequest r : pending) System.out.println(r.summary());
        if (pending.isEmpty()) {
            System.out.println("No pending requests");
            return;
        }
        String id = input.text("Request ID: ");
        AccountRequest request = hospital.pendingRequest(auth, id);
        int choice = input.number("1 Approve after identity check, 2 Reject, 0 Back: ", 0, 2);
        if (choice == 0) return;
        if (choice == 2) {
            auth.reject(id, input.password("Your administrator password: "));
            saved("Request rejected");
            return;
        }
        String department = "";
        String shift = "";
        String salary = "";
        String detail = "";
        if (!request.getRole().equals("Administrator")) {
            department = selectDepartment().getID();
            shift = input.text("Shift: ");
            salary = input.text("Salary: ");
            if (request.getRole().equals("Doctor")) detail = input.text("Fee: ");
            if (request.getRole().equals("Receptionist")) detail = input.text("Desk: ");
        }
        String account = auth.approve(id, department, shift, salary, detail, input.password("Your administrator password: "));
        saved("Approved. Login ID: " + account);
    }
}
