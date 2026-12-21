package people;

public class Administrator extends Staff {
    private static final long serialVersionUID = 1L;

    public Administrator(String id, String name) {
        super(id, name);
    }

    @Override
    public String getRole() {
        return "Administrator";
    }
}
