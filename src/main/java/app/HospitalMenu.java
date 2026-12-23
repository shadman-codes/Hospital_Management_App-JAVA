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
                System.out.println("1. Hospital administration");
                System.out.println("2. Reception and billing");
            } else if (person instanceof Receptionist) {
                System.out.println("1. Reception and billing");
            } else if (person instanceof Doctor) {
                System.out.println("1. My appointments");
                System.out.println("2. Complete appointment");
                System.out.println("3. My patients and medical records");
                System.out.println("4. Record diagnosis, allergy or note");
                System.out.println("5. Record prescription");
            } else if (person instanceof Nurse) {
                System.out.println("1. Assigned patients");
                System.out.println("2. View assigned patient's record");
                System.out.println("3. Add nursing note");
            } else if (person instanceof Patient) {
                System.out.println("1. Browse doctors");
                System.out.println("2. Book appointment");
                System.out.println("3. My appointments");
                System.out.println("4. Reschedule appointment");
                System.out.println("5. Cancel appointment");
                System.out.println("6. My admissions");
                System.out.println("7. My medical record");
                System.out.println("8. My bills and payments");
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
                System.out.println("\nHospital administration");
                System.out.println("1. Add department");
                System.out.println("2. Add room");
                System.out.println("3. Register staff");
                System.out.println("4. View staff");
                System.out.println("5. Update staff department, shift or salary");
                System.out.println("6. Change employment status");
                System.out.println("7. Assign department head");
                System.out.println("8. View departments and rooms");
                System.out.println("9. Edit or delete a room");
                System.out.println("10. Change doctor's consultation fee");
                System.out.println("11. Reset a user's forgotten password");
                System.out.println("12. Hospital report");
                System.out.println("13. Change my administrator name");
                System.out.println("14. Export summary to text");
                System.out.println("15. Review account requests");
                System.out.println("0. Back");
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
                System.out.println("\nReception and billing");
                System.out.println("1. Register patient");
                System.out.println("2. Search or view patient");
                System.out.println("3. View doctors");
                System.out.println("4. Book appointment");
                System.out.println("5. View appointments");
                System.out.println("6. Reschedule appointment");
                System.out.println("7. Cancel appointment");
                System.out.println("8. View rooms");
                System.out.println("9. Admit patient");
                System.out.println("10. View active admissions");
                System.out.println("11. Discharge patient and create bill");
                System.out.println("12. Assign nurse to admitted patient");
                System.out.println("13. Remove nurse assignment");
                System.out.println("14. View patient bills");
                System.out.println("15. Record payment");
                System.out.println("16. Apply bill discount");
                System.out.println("17. Add/remove waiting patient (until exit)");
                System.out.println("18. Show waiting list");
                System.out.println("0. Back");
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
                Appointment visit = choose("Open appointments", scheduled(doctor.getAppointments()));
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
            case 1 -> printList(nurse.getAssignedPatients());
            case 2 -> showRecord(choose("Assigned patients", nurse.getAssignedPatients()));
            case 3 -> {
                Patient patient = choose("Assigned patients", nurse.getAssignedPatients());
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
                Appointment visit = choose("Upcoming appointments", upcoming(patient));
                service.reschedule(visit, input.dateTime());
                saved("Appointment rescheduled");
            }
            case 5 -> {
                Appointment visit = choose("Upcoming appointments", upcoming(patient));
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
        Department department = new Department(input.text("Department ID (00-99): "), input.text("Department name: "));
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
        Room.Type[] types = Room.Type.values();
        for (int i = 0; i < types.length; i++) System.out.println((i + 1) + ". " + types[i]);
        System.out.println((types.length + 1) + ". Custom type");
        int choice = input.number("Room type (0 to cancel): ", 0, types.length + 1);
        if (choice == 0) return;
        if (choice > types.length) room.setTypeName(input.text("Room type name: "));
        else room.setType(types[choice - 1]);
        department.addRoom(room);
        saved("Room added");
    }

    private void registerStaff() throws HospitalException, IOException {
        int role = input.number("1. Doctor  2. Nurse  3. Receptionist: ", 1, 3);
        if (role != 3 && hospital.getDepartments().isEmpty()) throw new IllegalStateException("Add a department first");
        String name = input.text("Name: ");
        Department department = role == 3 ? null : selectDepartment();
        Staff staff;
        if (role == 1) {
            staff = new Doctor(hospital.nextID("Doctor", department), name, input.text("Specialization: "),
                    input.money("Consultation fee (BDT): "));
        } else if (role == 2) {
            staff = new Nurse(hospital.nextID("Nurse"), name, input.text("Qualification: "),
                    input.text("Registration number: "));
        } else {
            staff = new Receptionist(hospital.nextID("Receptionist"), name, input.text("Desk number: "));
        }
        if (department != null) staff.setDepartment(department);
        staff.setShift(input.text("Shift: "));
        staff.updateSalary(input.money("Salary (BDT): "));
        editContact(staff);
        register(staff);
    }

    private void registerPatient() throws HospitalException, IOException {
        Patient patient = new Patient(hospital.nextID("Patient"), input.text("Name: "),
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
        for (Staff member : hospital.getStaffMembers()) {
            System.out.println(member + " | " + member.getStatus() + " | " + departmentName(member)
                    + " | BDT " + member.getSalary() + " | " + member.getShift());
        }
    }

    private void updateStaff() throws IOException {
        Staff staff = selectStaff();
        Department department = staff instanceof Receptionist ? null : selectDepartment();
        String shift = input.text("Shift: ");
        BigDecimal salary = input.money("Salary (BDT): ");
        if (department != null) staff.setDepartment(department);
        staff.setShift(shift);
        staff.updateSalary(salary);
        saved("Staff details updated. Login ID unchanged: " + staff.getID());
    }

    private void changeStaffStatus() throws IOException {
        ArrayList<Staff> choices = new ArrayList<>();
        for (Staff member : hospital.getStaffMembers()) {
            if (member != auth.user() && !hospital.isFounder(member)) choices.add(member);
        }
        Staff staff = choose("Staff", choices);
        service.changeStaffStatus(staff, input.chooseEnum("Employment status", EmploymentStatus.values()));
        saved("Employment status changed");
    }

    private void assignHead() throws IOException {
        Department department = selectDepartment();
        ArrayList<Doctor> choices = new ArrayList<>();
        for (Doctor member : activeDoctors()) {
            if (member.getDepartment() == department) choices.add(member);
        }
        Doctor doctor = choose("Department doctors", choices);
        department.assignHead(doctor);
        saved("Department head assigned");
    }

    private void updateRoom() throws IOException {
        Room room = selectRoom(false);
        int option = input.number("1. Rate  2. Maintenance  3. Add beds  4. Room type  5. Delete: ", 1, 5);
        switch (option) {
            case 1 -> room.setDailyCharge(input.money("New daily rate (BDT): "));
            case 2 -> room.setUnderMaintenance(input.number("1. Under maintenance  2. Available: ", 1, 2) == 1);
            case 3 -> service.editRoom(room, room.getTypeName(), room.getDailyCharge(), input.number("Beds to add: ", 1, 1000));
            case 4 -> service.editRoom(room, input.text("Room type: "), room.getDailyCharge(), 0);
            case 5 -> {
                if (input.number("Delete room " + room.getRoomNumber() + "? 1 Yes, 0 Cancel: ", 0, 1) == 0) return;
                service.deleteRoom(room);
                saved("Room deleted");
                return;
            }
        }
        saved("Room updated");
    }

    private void changeFee() throws IOException {
        Doctor doctor = choose("Doctors", hospital.getDoctors());
        doctor.setConsultationFee(input.money("New consultation fee (BDT): "));
        saved("Fee updated");
    }

    private void showDepartments() {
        if (hospital.getDepartments().isEmpty()) System.out.println("No departments");
        for (Department department : hospital.getDepartments()) {
            System.out.println(department.getID() + " | " + department.getName() + " | Head: "
                    + department.headName());
            printList(department.getRooms());
        }
    }

    private void showDoctors() {
        printList(activeDoctors());
    }

    private void bookAppointment(Patient patient) throws HospitalException, IOException {
        Doctor doctor = choose("Available doctors", activeDoctors());
        LocalDateTime time = input.dateTime();
        int minutes = input.number("Duration in minutes: ", 5, 240);
        Appointment appointment = service.bookAppointment(patient, doctor, time, minutes, input.text("Reason: "));
        saved("Appointment booked");
        System.out.println(appointmentLabel(appointment));
    }

    private List<Appointment> scheduled(List<Appointment> appointments) {
        ArrayList<Appointment> result = new ArrayList<>();
        for (Appointment visit : appointments) {
            if (visit.getStatus() == Appointment.Status.SCHEDULED) result.add(visit);
        }
        return result;
    }

    private void reschedule(Patient patient) throws HospitalException, IOException {
        Appointment appointment = choose("Open appointments", scheduled(patient.getAppointments()));
        service.reschedule(appointment, input.dateTime());
        saved("Appointment rescheduled");
    }

    private void cancelAppointment(Patient patient) throws IOException {
        Appointment appointment = choose("Open appointments", scheduled(patient.getAppointments()));
        service.cancel(appointment);
        saved("Appointment cancelled");
    }

    private void showAppointments(List<Appointment> appointments) {
        printList(appointments);
    }

    private void admitPatient() throws HospitalException, IOException {
        Patient patient = selectPatient();
        Doctor doctor = choose("Active doctors", activeDoctors());
        Room room = selectRoom(true);
        Admission admission = service.admitPatient(patient, doctor, room);
        saved("Patient admitted");
        System.out.println(admissionLabel(admission));
    }

    private void showAdmissions(List<Admission> admissions) {
        printList(admissions);
    }

    private void dischargePatient() throws HospitalException, IOException {
        Admission stay = choose("Active admissions", service.activeAdmissions());
        Bill bill = service.dischargeAndBill(stay, input.money("Other charges (BDT): "));
        saved("Patient discharged and bill created");
        showBill(bill);
    }

    private void assignNurse() throws IOException {
        Admission stay = choose("Active admissions", service.activeAdmissions());
        ArrayList<Nurse> choices = new ArrayList<>();
        for (Nurse member : hospital.getNurses()) {
            if (member.isActive()) choices.add(member);
        }
        Nurse nurse = choose("Available nurses", choices);
        service.assignNurse(nurse, stay.getPatient());
        saved("Nurse assigned");
    }

    private void removeNurseAssignment() throws IOException {
        Nurse nurse = choose("Nurses", hospital.getNurses());
        Patient patient = choose("Assigned patients", nurse.getAssignedPatients());
        service.removeAssignment(nurse, patient);
        saved("Assignment removed");
    }

    private List<Bill> billsFor(Patient patient) {
        return service.billsFor(patient);
    }

    private void showBills(Patient patient) {
        List<Bill> bills = billsFor(patient);
        if (bills.isEmpty()) System.out.println("No bills");
        else for (Bill bill : bills) showBill(bill);
    }

    private void showBill(Bill bill) {
        System.out.println("\n" + bill.getID() + " | " + bill.getPatient().getName() + " | " + bill.statusLabel());
        System.out.println("Consultation: BDT " + bill.getConsultationCharge());
        System.out.println("Room: BDT " + bill.getRoomCharge());
        if (!bill.getOrderDetails().isEmpty()) System.out.println(bill.getOrderDetails());
        System.out.println("Other charges: BDT " + bill.getOtherCharges());
        System.out.println("Discount: BDT " + bill.getDiscount());
        System.out.println("Total: BDT " + bill.calculateTotal() + " | Paid: BDT " + bill.calculatePaidAmount()
                + " | Due: BDT " + bill.calculateDueAmount());
        for (Payment payment : bill.getPayments())
            System.out.println("Payment " + payment.getPaymentDate() + " | " + payment.getReceiptSummary());
    }

    private Bill chooseBill() {
        return choose("Patient bills", billsFor(selectPatient()));
    }

    private void recordPayment(Person person) throws HospitalException, IOException {
        Bill bill = chooseBill();
        BigDecimal amount = input.money("Received amount (BDT): ");
        Payment.Method method = input.chooseEnum("Payment methods", Payment.Method.values());
        Payment payment = new Payment(hospital.nextRecordID("PAY"), bill.getID(), amount, method);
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
        printList(record.getAllergies());
        System.out.println("Diagnoses");
        printList(record.getDiagnoses());
        System.out.println("Clinical notes");
        printList(record.getClinicalNotes());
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
        Prescription rx = new Prescription(hospital.nextRecordID("RX"), patient, doctor,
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
        return choose("Patients linked to your visits", service.patientsFor(doctor));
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
            String location = staff instanceof Receptionist r ? "Desk: " + r.getDeskNumber() : "Department: " + departmentName(staff);
            System.out.println(location + " | Shift: " + staff.getShift()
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
        String query = input.line("Search by ID, name or phone (blank for all): ").toLowerCase();
        ArrayList<Patient> matches = new ArrayList<>();
        for (Patient patient : hospital.getPatients()) {
            if (patient.getID().contains(query) || patient.getName().toLowerCase().contains(query)
                    || patient.getPhoneNumber().contains(query)) matches.add(patient);
        }
        return choose("Patients", matches);
    }

    private Staff selectStaff() {
        ArrayList<Staff> choices = new ArrayList<>();
        for (Staff member : hospital.getStaffMembers()) {
            if (!(member instanceof Administrator)) choices.add(member);
        }
        return choose("Staff", choices);
    }

    private Department selectDepartment() {
        return choose("Departments", hospital.getDepartments());
    }

    private Room selectRoom(boolean availableOnly) {
        Department department = selectDepartment();
        return choose("Rooms", availableOnly ? department.getAvailableRooms() : department.getRooms());
    }

    private String departmentName(Staff staff) {
        if (staff instanceof Receptionist) return "—";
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
        return room.getID() + " | " + room.getRoomNumber() + " | " + room.getTypeName() + " | "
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

    private List<Doctor> activeDoctors() {
        ArrayList<Doctor> doctors = new ArrayList<>();
        for (Doctor doctor : hospital.getDoctors()) {
            if (doctor.isActive()) doctors.add(doctor);
        }
        return doctors;
    }

    private List<Appointment> upcoming(Patient patient) {
        ArrayList<Appointment> result = new ArrayList<>();
        for (Appointment visit : patient.getAppointments()) {
            if (visit.isUpcoming()) result.add(visit);
        }
        return result;
    }

    private String label(Object item) {
        if (item instanceof Patient patient) return patientLabel(patient);
        if (item instanceof Doctor doctor) return doctorLabel(doctor);
        if (item instanceof Nurse nurse) return nurse + " | Assigned patients: " + nurse.getPatientCount();
        if (item instanceof Appointment visit) return appointmentLabel(visit);
        if (item instanceof Admission stay) return admissionLabel(stay);
        if (item instanceof Room room) return roomLabel(room);
        if (item instanceof Department department) return department.getID() + " | " + department.getName();
        if (item instanceof Bill bill)
            return bill.getID() + " | " + bill.statusLabel() + " | Due BDT " + bill.calculateDueAmount();
        return item.toString();
    }

    private <T> T choose(String title, List<T> items) {
        if (items.isEmpty()) throw new IllegalStateException("No " + title + " available");
        System.out.println(title);
        for (int i = 0; i < items.size(); i++) {
            System.out.println((i + 1) + ". " + label(items.get(i)));
        }
        int choice = input.number("Select (0 to cancel): ", 0, items.size());
        if (choice == 0) throw new IllegalArgumentException("Cancelled");
        return items.get(choice - 1);
    }

    private void printList(List<?> items) {
        if (items.isEmpty()) System.out.println("No entries");
        for (Object item : items) System.out.println(label(item));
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
            if (!request.getRole().equals("Receptionist")) department = selectDepartment().getID();
            shift = input.text("Shift: ");
            salary = input.text("Salary: ");
            if (request.getRole().equals("Doctor")) detail = input.text("Fee: ");
            if (request.getRole().equals("Receptionist")) detail = input.text("Desk: ");
        }
        String account = auth.approve(id, department, shift, salary, detail, input.password("Your administrator password: "));
        saved("Approved. Login ID: " + account);
    }
}
