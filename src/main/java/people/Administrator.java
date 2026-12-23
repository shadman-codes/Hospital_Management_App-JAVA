package people;

public class Administrator extends Staff {
    public Administrator(String id, String name) {
        super(id, name);
    }

    @Override
    public String getRole() {
        return "Administrator";
    }
}
