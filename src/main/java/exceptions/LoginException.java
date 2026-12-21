package exceptions;

public class LoginException extends HospitalException {
    private static final long serialVersionUID = 1L;

    public LoginException(String message) {
        super(message);
    }
}
