package people;

import java.io.Serializable;
import interfaces.ID;
import static storage.Checks.*;

public abstract class Person implements ID, Serializable {
    private static final long serialVersionUID = 1L;
    private final String id;
    private String name;

    protected Person(String id, String name) {
        this.id = text(id, "id");
        this.name = text(name, "name");
    }

    public String getID() { return id; }
    public String getName() { return name; }

    private String phoneNumber = "";
    private String address = "";
    private String email = "";

    public String getId() { return id; }
    public String getPhoneNumber() { return phoneNumber; }
    public String getAddress() { return address; }
    public String getEmail() { return email; }
    public void setName(String name) { this.name = text(name, "name"); }
    public void setPhoneNumber(String phone) { phoneNumber = checkedPhone(phone); }
    public void setAddress(String address) { this.address = text(address, "address"); }
    public void setEmail(String email) { this.email = checkedEmail(email); }

    public abstract String getRole();

    @Override
    public String toString() { return getRole() + " " + id + " - " + name; }

    public static String checkedPhone(String value) {
        String phone = text(value, "Phone");
        int digits = 0;
        String result = "";
        for (int i = 0; i < phone.length(); i++) {
            char c = phone.charAt(i);
            if (c >= '0' && c <= '9') {
                digits++;
                result += c;
            } else if (i == 0 && c == '+') result += c;
            else if (c != ' ' && c != '-')
                throw new IllegalArgumentException("Use digits and an optional leading + for the phone number");
        }
        if (digits < 7 || digits > 15)
            throw new IllegalArgumentException("Phone must have 7 to 15 digits");
        return result;
    }

    public static String checkedEmail(String value) {
        String email = text(value, "Email");
        int at = -1;
        int lastDot = -1;
        String message = "Use an email like name@example.com";
        for (int i = 0; i < email.length(); i++) {
            char c = email.charAt(i);
            if (c == '@') {
                if (at >= 0 || i == 0 || lastDot == i - 1) throw new IllegalArgumentException(message);
                at = i;
            } else if (c == '.') {
                if (i == 0 || lastDot == i - 1 || at == i - 1) throw new IllegalArgumentException(message);
                lastDot = i;
            } else {
                boolean letter = c >= 'a' && c <= 'z' || c >= 'A' && c <= 'Z';
                boolean digit = c >= '0' && c <= '9';
                boolean special = c == '-' || (at < 0 && (c == '_' || c == '+'));
                if (!letter && !digit && !special) throw new IllegalArgumentException(message);
            }
        }
        if (at < 1 || lastDot <= at + 1 || lastDot == email.length() - 1)
            throw new IllegalArgumentException(message);
        return email;
    }
}
