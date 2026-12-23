package exceptions;

public class AppointmentConflictException extends HospitalException {
    public AppointmentConflictException(String message) {
        super(message);
    }
}
