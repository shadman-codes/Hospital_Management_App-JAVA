package exceptions;

public class DuplicateIdException extends HospitalException {
    private static final long serialVersionUID = 1L;

    public DuplicateIdException(String message) {
        super(message);
    }
}
