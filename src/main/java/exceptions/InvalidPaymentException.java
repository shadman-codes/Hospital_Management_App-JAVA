package exceptions;

public class InvalidPaymentException extends HospitalException {
    public InvalidPaymentException(String message) {
        super(message);
    }
}
