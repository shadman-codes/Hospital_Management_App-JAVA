package management;

import java.io.Serializable;
import java.util.*;
import interfaces.ID;
import static storage.Checks.*;
import people.*;
import exceptions.*;
import login.AccountStore;
import login.AccountRequest;
import services.AuthService;
import management.billings.Bill;

public class Hospital implements ID, Serializable {
    private static final long serialVersionUID = 1L;
    private final String id;
    private String name;

    public Hospital(String id) {
        this.id = text(id, "id");
    }

    public Hospital(String id, String name) {
        this(id);
        this.name = text(name, "name");
    }

    public String getID() { return id; }
    public String getName() { return needsHospital() ? "Hospital" : name; }

    public boolean needsHospital() { return name == null; }

    public void addHospital(AuthService auth, String hospitalName) {
        auth.requireHospital(this);
        auth.requireAdministrator();
        if (!needsHospital()) throw new IllegalStateException("A hospital already exists");
        name = text(hospitalName, "Hospital name");
    }

    private final LinkedHashMap<String, Person> people = new LinkedHashMap<>();
    private final LinkedHashMap<String, Department> departments = new LinkedHashMap<>();
    private final LinkedHashMap<String, Bill> bills = new LinkedHashMap<>();
    private final AccountStore accounts = new AccountStore();

    public String nextID(Class<? extends Person> role) {
        int prefix;
        if (role == Doctor.class) prefix = 1;
        else if (role == Nurse.class) prefix = 2;
        else if (role == Receptionist.class) prefix = 3;
        else if (role == Administrator.class) prefix = 4;
        else if (role == Patient.class) prefix = 5;
        else throw new IllegalArgumentException("Unknown role");
        for (int i = 1; i < 10000; i++) {
            String candidate = String.valueOf(prefix * 10000 + i);
            if (!people.containsKey(candidate)) return candidate;
        }
        throw new IllegalStateException("ID range exhausted");
    }

    public void initialize(Administrator first, char[] password) throws HospitalException {
        if (!people.isEmpty() || !first.getID().equals("40001"))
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
            if (!candidate.getID().equals(nextID(Patient.class))) throw new IllegalArgumentException("Invalid patient ID");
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
            if (person instanceof Doctor) expected = nextID(Doctor.class);
            else if (person instanceof Nurse) expected = nextID(Nurse.class);
            else expected = nextID(Receptionist.class);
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
        if (people.containsKey(key)) throw new DuplicateIdException("ID already registered");
        accounts.setPassword(key, password);
        people.put(key, person);
    }

    public Person login(String id, char[] password) throws LoginException {
        Person person = people.get(id);
        if (person == null) throw new LoginException("Invalid ID or password");
        accounts.verify(id, password);
        if (person instanceof Staff staff && !staff.isActive())
            throw new LoginException("Staff account inactive");
        return person;
    }

    public void resetPassword(String id, char[] current, char[] replacement) throws LoginException {
        if (!people.containsKey(id)) throw new LoginException("Invalid ID or password");
        accounts.resetPassword(id, current, replacement);
    }

    public void resetForgottenPassword(AuthService auth, String id, char[] proof, char[] replacement) throws LoginException {
        auth.requireHospital(this);
        auth.requireAdministrator();
        accounts.verify(auth.user().getID(), proof);
        if (auth.user().getID().equals(id)) throw new LoginException("Use Change password for your own account");
        if (!people.containsKey(id)) throw new LoginException("Account not found");
        accounts.replacePassword(id, replacement);
    }

    public Department findDepartment(String id) {
        return departments.get(id);
    }

    public List<Doctor> getDoctors() {
        return people.values().stream().filter(Doctor.class::isInstance)
                .map(Doctor.class::cast).toList();
    }

    public List<Nurse> getNurses() {
        return people.values().stream().filter(Nurse.class::isInstance)
                .map(Nurse.class::cast).toList();
    }

    public Person findPerson(String id) { return people.get(id); }
    public List<Patient> getPatients() {
        return people.values().stream().filter(Patient.class::isInstance).map(Patient.class::cast).toList();
    }

    public List<Staff> getStaffMembers() {
        return people.values().stream().filter(Staff.class::isInstance).map(Staff.class::cast).toList();
    }

    public List<Staff> getStaffIn(Department department) {
        return getStaffMembers().stream().filter(s -> s.getDepartment() == department).toList();
    }

    public void addDepartment(Department department) throws DuplicateIdException {
        if (departments.putIfAbsent(department.getID(), department) != null)
            throw new DuplicateIdException("Duplicate department");
    }

    public List<Department> getDepartments() { return List.copyOf(departments.values()); }

    public void addBill(Bill bill) throws DuplicateIdException {
        if (people.get(bill.getPatient().getID()) != bill.getPatient())
            throw new IllegalArgumentException("Register patient first");
        if (bills.putIfAbsent(bill.getID(), bill) != null)
            throw new DuplicateIdException("Duplicate bill");
    }

    public Bill findBill(String id) { return bills.get(id); }
    public List<Bill> getBills() { return List.copyOf(bills.values()); }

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
            if (staff instanceof Doctor) expected = nextID(Doctor.class);
            else if (staff instanceof Receptionist) expected = nextID(Receptionist.class);
            else if (staff instanceof Nurse) expected = nextID(Nurse.class);
            else expected = nextID(Administrator.class);
            if (people.containsKey(assigned) || !assigned.equals(expected))
                throw new IllegalArgumentException("Invalid account ID");
            accounts.activate(id, assigned);
            people.put(assigned, staff);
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
        for (Person person : people.values()) {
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
}
