package people;

import storage.Checks;

public class Receptionist extends Staff {
    private String deskNumber;

    public Receptionist(String id, String name, String deskNumber) {
        super(id, name);
        this.deskNumber = Checks.text(deskNumber, "deskNumber");
    }

    public String getDeskNumber() { return deskNumber; }

    @Override
    public String getRole() { return "Receptionist"; }

    public void setDeskNumber(String desk) { deskNumber = Checks.text(desk, "desk"); }
}
