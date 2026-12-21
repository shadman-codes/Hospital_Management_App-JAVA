package exceptions;

public class InvalidPaymentException extends HospitalException {
    private static final long serialVersionUID = 1L;

    public InvalidPaymentException(String message) {
        super(message);
    }
}
