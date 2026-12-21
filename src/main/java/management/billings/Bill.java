package management.billings;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import interfaces.ID;
import static storage.Checks.*;
import people.Patient;
import exceptions.InvalidPaymentException;

public class Bill implements ID, Serializable {
    private static final long serialVersionUID = 1L;
    private final String id;
    private final Patient patient;
    private final BigDecimal consultationCharge;
    private final BigDecimal roomCharge;
    private final BigDecimal otherCharges;

    public Bill(String id, Patient patient, BigDecimal consultationCharge, BigDecimal roomCharge, BigDecimal otherCharges) {
        this.id = text(id, "id");
        this.patient = Objects.requireNonNull(patient);
        this.consultationCharge = money(consultationCharge);
        this.roomCharge = money(roomCharge);
        this.otherCharges = money(otherCharges);
    }

    public String getID() { return id; }
    public Patient getPatient() { return patient; }
    public BigDecimal getConsultationCharge() { return consultationCharge; }
    public BigDecimal getRoomCharge() { return roomCharge; }
    public BigDecimal getOtherCharges() { return otherCharges; }

    public enum Status { UNPAID, PARTIALLY_PAID, PAID }
    private final LocalDateTime issuedAt = LocalDateTime.now();
    private final LinkedHashMap<String, Payment> payments = new LinkedHashMap<>();
    private ArrayList<String> changes = new ArrayList<>();
    private BigDecimal discount = BigDecimal.ZERO;

    public LocalDateTime getIssuedAt() { return issuedAt; }
    public List<Payment> getPayments() { return List.copyOf(payments.values()); }
    public BigDecimal getDiscount() { return discount; }

    private BigDecimal subtotal() { return consultationCharge.add(roomCharge).add(otherCharges); }
    public BigDecimal calculateTotal() { return subtotal().subtract(discount); }
    public BigDecimal calculatePaidAmount() {
        return payments.values().stream().map(Payment::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal calculateDueAmount() { return calculateTotal().subtract(calculatePaidAmount()); }
    public boolean isFullyPaid() { return calculateDueAmount().signum() == 0; }
    public Status getStatus() {
        if (isFullyPaid()) return Status.PAID;
        return payments.isEmpty() ? Status.UNPAID : Status.PARTIALLY_PAID;
    }

    public String statusLabel() {
        if (isFullyPaid() && payments.isEmpty() && discount.signum() > 0) return "WAIVED";
        if (subtotal().signum() == 0) return "NO CHARGE";
        return getStatus().name();
    }

    public void applyDiscount(BigDecimal value) throws InvalidPaymentException {
        BigDecimal amount = money(value);
        if (isFullyPaid() && discount.signum() == 0 && amount.compareTo(discount) != 0)
            throw new InvalidPaymentException("Paid bills cannot be changed");
        if (amount.add(calculatePaidAmount()).compareTo(subtotal()) > 0)
            throw new InvalidPaymentException("Discount exceeds remaining charges");
        discount = amount;
    }

    public void addPayment(Payment payment) throws InvalidPaymentException {
        if (!id.equals(payment.getBillId()) || payments.containsKey(payment.getID())
                || payment.getAmount().compareTo(calculateDueAmount()) > 0)
            throw new InvalidPaymentException("Wrong bill, duplicate payment or overpayment");
        payments.put(payment.getID(), payment);
    }

    public void applyDiscount(BigDecimal value, String actor, boolean administrator) throws InvalidPaymentException {
        String account = text(actor, "Account ID");
        BigDecimal amount = money(value);
        if (!administrator && (amount.add(calculatePaidAmount()).compareTo(subtotal()) == 0 || isFullyPaid()))
            throw new InvalidPaymentException("Only an administrator can waive a bill or change a settled discount");
        BigDecimal old = discount;
        applyDiscount(amount);
        if (old.compareTo(discount) != 0)
            logChange("Discount " + old + " to " + discount + " BDT by " + account);
    }

    public void addPayment(Payment payment, String actor) throws InvalidPaymentException {
        String account = text(actor, "Account ID");
        addPayment(payment);
        logChange("Payment " + payment.getID() + " BDT " + payment.getAmount() + " by " + account);
    }

    private void logChange(String entry) {
        if (changes == null) changes = new ArrayList<>();
        changes.add(entry);
    }

    public String changeHistory() {
        String result = "";
        if (changes != null) {
            for (String change : changes) result += change + "\n";
        }
        return result;
    }
}
