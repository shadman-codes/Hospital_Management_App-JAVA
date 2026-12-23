package services;

import exceptions.*;
import login.AccountRequest;
import management.Hospital;
import management.records.Appointment;
import people.*;
import java.util.ArrayList;

public final class AuthService {
    private final Hospital hospital;
    private Person currentUser;

    public AuthService(Hospital hospital) {
        this.hospital = hospital;
    }

    public Person signIn(String id, char[] password) throws LoginException {
        signOut();
        currentUser = hospital.login(id, password);
        return currentUser;
    }

    public void signOut() { currentUser = null; }

    public Person user() {
        if (currentUser == null || hospital.findPerson(currentUser.getID()) != currentUser)
            throw new IllegalStateException("Sign in first");
        if (currentUser instanceof Staff && !((Staff) currentUser).isActive()) {
            signOut();
            throw new IllegalStateException("Account inactive");
        }
        return currentUser;
    }

    public void requireHospital(Hospital expected) {
        if (hospital != expected) throw new IllegalStateException("Wrong hospital");
    }

    public void requireAdministrator() {
        if (!(user() instanceof Administrator)) throw new IllegalStateException("Administrator access required");
    }

    public void requireDesk() {
        if (!(user() instanceof Administrator) && !(user() instanceof Receptionist))
            throw new IllegalStateException("Reception access required");
    }

    public void requireRegistrationAccess() {
        if (currentUser != null) requireDesk();
    }

    public void requireDeskOrOwner(Patient patient) {
        if (user() != patient) requireDesk();
    }

    public void checkChange(Appointment visit) {
        requireDeskOrOwner(visit.getPatient());
        if (user() instanceof Patient && !visit.isUpcoming())
            throw new IllegalStateException("Only upcoming appointments may be changed");
    }

    public void register(Person person, char[] password) throws HospitalException {
        hospital.register(this, person, password);
    }

    public void resetOther(String id, char[] proof, char[] replacement) throws LoginException {
        hospital.resetForgottenPassword(this, id, proof, replacement);
    }

    public ArrayList<AccountRequest> pending() {
        return hospital.pendingRequests(this);
    }

    public String request(String role, String name, String phone, String email, String address,
                          String specialty, String registration, char[] password) throws LoginException {
        if (currentUser != null) throw new IllegalStateException("Sign out first");
        return hospital.submitRequest(role, name, phone, email, address, specialty, registration, password);
    }

    public String requestStatus(String id, char[] password) throws LoginException {
        return hospital.requestStatus(id, password);
    }

    public String recoverID(String email, char[] password) throws LoginException {
        return hospital.recoverID(email, password);
    }

    public void reject(String requestID, char[] proof) throws LoginException {
        hospital.review(this, requestID, null, proof);
    }

    public String approve(String requestID, String departmentID, String shift, String salary,
                          String jobDetail, char[] proof) throws LoginException {
        requireAdministrator();
        AccountRequest request = hospital.pendingRequest(this, requestID);
        String role = request.getRole();
        String name = request.getName();
        Staff staff;
        if (role.equals("Administrator")) {
            staff = new Administrator(hospital.nextID("Administrator"), name);
        } else {
            if (!role.equals("Receptionist") && hospital.findDepartment(departmentID) == null)
                throw new IllegalArgumentException("Select an existing department");
            if (role.equals("Doctor"))
                staff = new Doctor(hospital.nextID("Doctor", hospital.findDepartment(departmentID)), name, request.getSpecialty(), storage.Checks.parseMoney(jobDetail));
            else if (role.equals("Nurse"))
                staff = new Nurse(hospital.nextID("Nurse"), name, request.getSpecialty(), request.getRegistration());
            else staff = new Receptionist(hospital.nextID("Receptionist"), name, jobDetail);
            if (!(staff instanceof Receptionist)) staff.setDepartment(hospital.findDepartment(departmentID));
            staff.setShift(shift);
            staff.updateSalary(storage.Checks.parseMoney(salary));
        }
        staff.setPhoneNumber(request.getPhone());
        staff.setAddress(request.getAddress());
        staff.setEmail(request.getEmail());
        hospital.review(this, requestID, staff, proof);
        return staff.getID();
    }
}
