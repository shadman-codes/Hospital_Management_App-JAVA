package exceptions;

public class AppointmentConflictException extends HospitalException {
    private static final long serialVersionUID = 1L;

    public AppointmentConflictException(String message) {
        super(message);
    }
}
