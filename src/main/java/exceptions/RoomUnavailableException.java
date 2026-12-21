package exceptions;

public class RoomUnavailableException extends HospitalException {
    private static final long serialVersionUID = 1L;

    public RoomUnavailableException(String message) {
        super(message);
    }
}
