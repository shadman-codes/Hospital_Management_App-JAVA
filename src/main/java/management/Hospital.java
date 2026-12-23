package management;

import java.io.Serializable;
import java.util.*;
import interfaces.ID;
import storage.Checks;
import people.*;
import exceptions.*;
import login.AccountStore;
import login.AccountRequest;
import services.AuthService;
import management.billings.Bill;
import management.records.Appointment;

public class Hospital implements ID, Serializable {
    private final String id;
    private String name;

    public Hospital(String id) {
        this.id = Checks.text(id, "id");
    }

    public Hospital(String id, String name) {
        this(id);
        this.name = Checks.text(name, "name");
    }

    public String getID() { return id; }
    public String getName() { return needsHospital() ? "Hospital" : name; }

    public boolean needsHospital() { return name == null; }

    public void addHospital(AuthService auth, String hospitalName) {
        auth.requireHospital(this);
        auth.requireAdministrator();
        if (!needsHospital()) throw new IllegalStateException("A hospital already exists");
        name = Checks.text(hospitalName, "Hospital name");
    }

    private final ArrayList<Person> people = new ArrayList<>();
    private final ArrayList<Department> departments = new ArrayList<>();
    private final ArrayList<Bill> bills = new ArrayList<>();
    private final AccountStore accounts = new AccountStore();

    private int recordNumber;

    public String nextRecordID(String prefix) {
        recordNumber++;
        return prefix + "-" + recordNumber;
    }

    public String nextID(String role) {
        if (role.equals("Nurse")) return availableID("2", 4);
        if (role.equals("Receptionist")) return availableID("3", 4);
        if (role.equals("Administrator")) return availableID("0", 4);
        if (role.equals("Patient")) return availableID("5", 4);
        if (role.equals("Doctor")) throw new IllegalArgumentException("Choose a department for the doctor");
        throw new IllegalArgumentException("Unknown role");
    }

    public String nextID(String role, Department department) {
        if (!role.equals("Doctor")) return nextID(role);
        if (department == null || findDepartment(department.getID()) != department)
            throw new IllegalArgumentException("Select a registered department");
        if (!department.hasNumericCode()) return availableID("1", 4);
        return availableID("1" + department.getID(), 2);
    }

    private String availableID(String prefix, int digits) {
        int limit = digits == 2 ? 99 : 9999;
        boolean[] used = new boolean[limit + 1];
        for (Person person : people) {
            String id = person.getID();
            if (id.startsWith(prefix)) {
                int number = Integer.parseInt(id.substring(prefix.length()));
                used[number] = true;
            }
        }
        for (int number = 1; number <= limit; number++) {
            if (!used[number]) {
                String suffix = String.valueOf(number);
                while (suffix.length() < digits) suffix = "0" + suffix;
                return prefix + suffix;
            }
        }
        throw new IllegalStateException("No more IDs available for prefix " + prefix);
    }

    public boolean isFounder(Staff member) {
        return !people.isEmpty() && people.get(0) == member;
    }

    public void initialize(Administrator first, char[] password) throws HospitalException {
        if (!people.isEmpty() || !first.getID().equals("00001"))
            throw new IllegalStateException("Setup has already finished");
        store(first, password);
    }

    public void register(AuthService auth, Person person, char[] password) throws HospitalException {
        auth.requireHospital(this);
        if (people.isEmpty() || needsHospital()) throw new IllegalStateException("Complete hospital setup first");
        if (person instanceof Patient) {
            auth.requireRegistrationAccess();
            Patient candidate = (Patient) person;
            if (candidate.getDateOfBirth() == null || candidate.getPhoneNumber().isEmpty()
                    || candidate.getAddress().isEmpty() || candidate.getEmail().isEmpty())
                throw new IllegalArgumentException("Complete the patient details");
            if (!candidate.getID().equals(nextID("Patient"))) throw new IllegalArgumentException("Invalid patient ID");
            for (Patient p : getPatients()) {
                boolean sameName = p.getName().equalsIgnoreCase(candidate.getName());
                boolean samePhone = p.getPhoneNumber().equals(candidate.getPhoneNumber());
                boolean sameBirth = candidate.getDateOfBirth().equals(p.getDateOfBirth());
                boolean sameEmail = p.getEmail().equalsIgnoreCase(candidate.getEmail());
                if (sameName && (samePhone || sameBirth || sameEmail) || sameEmail && sameBirth)
                    throw new IllegalArgumentException("Possible existing registration. Contact the administrator for verification.");
            }
        } else {
            auth.requireAdministrator();
            if (!(person instanceof Doctor || person instanceof Nurse || person instanceof Receptionist))
                throw new IllegalArgumentException("Additional administrators require an approved request");
            String expected;
            if (person instanceof Doctor doctor) expected = nextID("Doctor", doctor.getDepartment());
            else if (person instanceof Nurse) expected = nextID("Nurse");
            else expected = nextID("Receptionist");
            if (!expected.equals(person.getID())) throw new IllegalArgumentException("Invalid staff ID");
            for (Staff staff : getStaffMembers()) {
                if (person.getName().equalsIgnoreCase(staff.getName())
                        && (person.getPhoneNumber().equals(staff.getPhoneNumber())
                        || person.getEmail().equalsIgnoreCase(staff.getEmail())))
                    throw new IllegalArgumentException("Possible existing staff account");
            }
        }
        store(person, password);
    }

    private void store(Person person, char[] password) throws HospitalException {
        String key = person.getID();
        if (findPerson(key) != null) throw new DuplicateIdException("ID already registered");
        accounts.setPassword(key, password);
        people.add(person);
    }

    public Person login(String id, char[] password) throws LoginException {
        Person person = findPerson(id);
        if (person == null) throw new LoginException("Invalid ID or password");
        accounts.verify(id, password);
        if (person instanceof Staff staff && !staff.isActive())
            throw new LoginException("Staff account inactive");
        return person;
    }

    public void resetPassword(String id, char[] current, char[] replacement) throws LoginException {
        if (findPerson(id) == null) throw new LoginException("Invalid ID or password");
        accounts.resetPassword(id, current, replacement);
    }

    public void resetForgottenPassword(AuthService auth, String id, char[] proof, char[] replacement) throws LoginException {
        auth.requireHospital(this);
        auth.requireAdministrator();
        accounts.verify(auth.user().getID(), proof);
        if (auth.user().getID().equals(id)) throw new LoginException("Use Change password for your own account");
        if (findPerson(id) == null) throw new LoginException("Account not found");
        accounts.replacePassword(id, replacement);
    }

    public Department findDepartment(String id) {
        for (Department department : departments) {
            if (department.getID().equals(id)) return department;
        }
        return null;
    }

    public Person findPerson(String id) {
        for (Person person : people) {
            if (person.getID().equals(id)) return person;
        }
        return null;
    }

    public List<Doctor> getDoctors() {
        ArrayList<Doctor> result = new ArrayList<>();
        for (Person person : people) {
            if (person instanceof Doctor match) result.add(match);
        }
        return result;
    }

    public List<Nurse> getNurses() {
        ArrayList<Nurse> result = new ArrayList<>();
        for (Person person : people) {
            if (person instanceof Nurse match) result.add(match);
        }
        return result;
    }

    public List<Patient> getPatients() {
        ArrayList<Patient> result = new ArrayList<>();
        for (Person person : people) {
            if (person instanceof Patient match) result.add(match);
        }
        return result;
    }

    public List<Staff> getStaffMembers() {
        ArrayList<Staff> result = new ArrayList<>();
        for (Person person : people) {
            if (person instanceof Staff match) result.add(match);
        }
        return result;
    }

    public List<Staff> getStaffIn(Department department) {
        ArrayList<Staff> result = new ArrayList<>();
        for (Staff member : getStaffMembers()) {
            if (member.getDepartment() == department) result.add(member);
        }
        return result;
    }

    public void addDepartment(Department department) throws DuplicateIdException {
        if (findDepartment(department.getID()) != null)
            throw new DuplicateIdException("Duplicate department");
        departments.add(department);
    }

    public List<Department> getDepartments() { return List.copyOf(departments); }

    public void addBill(Bill bill) throws DuplicateIdException {
        if (findPerson(bill.getPatient().getID()) != bill.getPatient())
            throw new IllegalArgumentException("Register patient first");
        if (findBill(bill.getID()) != null)
            throw new DuplicateIdException("Duplicate bill");
        bills.add(bill);
    }

    public Bill findBill(String id) {
        for (Bill bill : bills) {
            if (bill.getID().equals(id)) return bill;
        }
        return null;
    }
    public List<Bill> getBills() { return List.copyOf(bills); }

    private ArrayList<String[]> requests = new ArrayList<>();

    private ArrayList<String[]> requestRows() {
        if (requests == null) requests = new ArrayList<>();
        return requests;
    }

    private void checkStaffIdentity(String email, String phone, String registration) {
        for (Staff member : getStaffMembers()) {
            if (email.equalsIgnoreCase(member.getEmail()) || phone.equals(member.getPhoneNumber())
                    || member instanceof Nurse && registration.equalsIgnoreCase(((Nurse) member).getRegistrationNumber()))
                throw new IllegalArgumentException("Contact the administrator to verify this registration");
        }
    }

    public String submitRequest(String role, String name, String phone, String email, String address,
                                String specialty, String registration, char[] password) throws LoginException {
        if (people.isEmpty() || needsHospital()) throw new IllegalStateException("Complete setup first");
        String id = "R-" + (requestRows().size() + 1);
        AccountRequest request = new AccountRequest(id, role, name, phone, email, address, specialty, registration);
        checkStaffIdentity(request.getEmail(), request.getPhone(), request.getRegistration());
        for (String[] row : requestRows()) {
            AccountRequest other = new AccountRequest(row);
            if (other.isPending() && (other.getEmail().equalsIgnoreCase(request.getEmail())
                    || other.getPhone().equals(request.getPhone())
                    || !request.getRegistration().isEmpty() && other.getRegistration().equalsIgnoreCase(request.getRegistration())))
                throw new IllegalArgumentException("Contact the administrator to verify this registration");
        }
        accounts.setPassword(id, password);
        requests.add(request.asRow());
        return id;
    }

    public ArrayList<AccountRequest> pendingRequests(AuthService auth) {
        auth.requireHospital(this);
        auth.requireAdministrator();
        ArrayList<AccountRequest> pending = new ArrayList<>();
        for (String[] row : requestRows()) {
            AccountRequest r = new AccountRequest(row);
            if (r.isPending()) pending.add(r);
        }
        return pending;
    }

    public AccountRequest pendingRequest(AuthService auth, String id) {
        for (AccountRequest r : pendingRequests(auth)) {
            if (r.getRequestID().equals(id)) return r;
        }
        throw new IllegalArgumentException("No pending request with that ID");
    }

    public void review(AuthService auth, String id, Staff staff, char[] proof) throws LoginException {
        AccountRequest request = pendingRequest(auth, id);
        String reviewer = auth.user().getID();
        accounts.verify(reviewer, proof);
        String assigned = "";
        if (staff != null) {
            if (!staff.getRole().equals(request.getRole()) || !staff.getName().equals(request.getName())
                    || !staff.getEmail().equals(request.getEmail()) || !staff.getPhoneNumber().equals(request.getPhone()))
                throw new IllegalArgumentException("Staff details do not match the request");
            checkStaffIdentity(staff.getEmail(), staff.getPhoneNumber(), request.getRegistration());
            assigned = staff.getID();
            String expected;
            if (staff instanceof Doctor) expected = nextID("Doctor", staff.getDepartment());
            else if (staff instanceof Receptionist) expected = nextID("Receptionist");
            else if (staff instanceof Nurse) expected = nextID("Nurse");
            else expected = nextID("Administrator");
            if (findPerson(assigned) != null || !assigned.equals(expected))
                throw new IllegalArgumentException("Invalid account ID");
            accounts.activate(id, assigned);
            people.add(staff);
        }
        for (int i = 0; i < requests.size(); i++) {
            if (requests.get(i)[0].equals(id)) {
                requests.set(i, request.reviewedRow(reviewer, assigned));
                return;
            }
        }
    }

    public String requestStatus(String id, char[] password) throws LoginException {
        for (String[] row : requestRows()) {
            AccountRequest r = new AccountRequest(row);
            if (r.getRequestID().equals(id)) {
                if (!r.getAccountID().isEmpty()) {
                    accounts.verify(r.getAccountID(), password);
                    return "Approved. Sign in with ID " + r.getAccountID();
                }
                accounts.verify(id, password);
                return r.getStatus();
            }
        }
        throw new LoginException("Invalid ID or password");
    }

    public String recoverID(String email, char[] password) throws LoginException {
        Person match = null;
        for (Person person : people) {
            if (!person.getEmail().isEmpty() && person.getEmail().equalsIgnoreCase(email)) {
                if (match != null) throw new LoginException("Cannot verify. Ask an administrator for help.");
                match = person;
            }
        }
        if (match == null) throw new LoginException("Cannot verify. Ask an administrator for help.");
        try {
            login(match.getID(), password);
        } catch (LoginException e) {
            throw new LoginException("Cannot verify. Ask an administrator for help.");
        }
        return match.getID();
    }

    private void readObject(java.io.ObjectInputStream input) throws java.io.IOException, ClassNotFoundException {
        input.defaultReadObject();
        for (Patient patient : getPatients()) {
            for (Appointment visit : patient.getAppointments()) {
                visit.getDoctor().addAppointment(visit);
            }
            for (Admission stay : patient.getAdmissionHistory()) {
                if (stay.isActive()) stay.getRoom().occupy(stay);
            }
        }
    }
}
