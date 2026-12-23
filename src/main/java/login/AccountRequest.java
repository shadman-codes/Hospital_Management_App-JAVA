package login;

import people.Person;
import storage.Checks;

public final class AccountRequest {
    private final String requestID;
    private final String role;
    private final String name;
    private final String phone;
    private final String email;
    private final String address;
    private final String specialty;
    private final String registration;
    private final String status;
    private final String reviewedBy;
    private final String accountID;

    public AccountRequest(String id, String role, String name, String phone, String email,
                          String address, String specialty, String registration) {
        this(new String[]{id, role, name, phone, email, address, specialty, registration, "Pending", "", ""});
    }

    public AccountRequest(String[] row) {
        requestID = Checks.text(row[0], "Request ID");
        role = Checks.text(row[1], "Role");
        if (!role.equals("Doctor") && !role.equals("Nurse") && !role.equals("Receptionist")
                && !role.equals("Administrator")) throw new IllegalArgumentException("Invalid staff role");
        name = Checks.text(row[2], "Name");
        phone = Person.checkedPhone(row[3]);
        email = Person.checkedEmail(row[4]);
        address = Checks.text(row[5], "Address");
        if (role.equals("Doctor")) specialty = Checks.text(row[6], "Specialization");
        else if (role.equals("Nurse")) specialty = Checks.text(row[6], "Qualification");
        else specialty = "";
        registration = role.equals("Nurse") ? Checks.text(row[7], "Registration number") : "";
        status = row[8];
        reviewedBy = row[9];
        accountID = row[10];
    }

    public String[] asRow() {
        return new String[]{requestID, role, name, phone, email, address, specialty, registration,
                status, reviewedBy, accountID};
    }

    public String[] reviewedRow(String administrator, String assignedID) {
        if (!isPending()) throw new IllegalStateException("This request has already been reviewed");
        String[] row = asRow();
        row[8] = assignedID.equals("") ? "Rejected" : "Approved";
        row[9] = administrator;
        row[10] = assignedID;
        return row;
    }

    public String getRequestID() { return requestID; }
    public String getRole() { return role; }
    public String getName() { return name; }
    public String getPhone() { return phone; }
    public String getEmail() { return email; }
    public String getAddress() { return address; }
    public String getSpecialty() { return specialty; }
    public String getRegistration() { return registration; }
    public String getStatus() { return status; }
    public String getReviewedBy() { return reviewedBy; }
    public String getAccountID() { return accountID; }
    public boolean isPending() { return status.equals("Pending"); }

    public String summary() {
        String value = requestID + " | " + role + " | " + name + "\n" + email + " | " + phone + "\n" + address;
        if (!specialty.equals("")) value += "\n" + specialty;
        if (!registration.equals("")) value += " | " + registration;
        return value;
    }
}
