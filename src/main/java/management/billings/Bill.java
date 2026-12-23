package management.billings;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import interfaces.ID;
import storage.Checks;
import people.Patient;
import exceptions.InvalidPaymentException;

public class Bill implements ID, Serializable {
    private final String id;
    private String orderDetails;

    public Bill(String id, Patient patient, String details, BigDecimal total) {
        this(id, patient, BigDecimal.ZERO, BigDecimal.ZERO, total);
        orderDetails = Checks.text(details, "Order details");
    }

    public String getOrderDetails() {
        return orderDetails == null ? "" : orderDetails;
    }

    private final Patient patient;
    private final BigDecimal consultationCharge;
    private final BigDecimal roomCharge;
    private final BigDecimal otherCharges;

    public Bill(String id, Patient patient, BigDecimal consultationCharge, BigDecimal roomCharge, BigDecimal otherCharges) {
        this.id = Checks.text(id, "id");
        this.patient = Checks.required(patient);
        this.consultationCharge = Checks.money(consultationCharge);
        this.roomCharge = Checks.money(roomCharge);
        this.otherCharges = Checks.money(otherCharges);
    }

    public String getID() { return id; }
    public Patient getPatient() { return patient; }
    public BigDecimal getConsultationCharge() { return consultationCharge; }
    public BigDecimal getRoomCharge() { return roomCharge; }
    public BigDecimal getOtherCharges() { return otherCharges; }

    public enum Status { UNPAID, PARTIALLY_PAID, PAID }
    private final LocalDateTime issuedAt = LocalDateTime.now();
    private final ArrayList<Payment> payments = new ArrayList<>();
    private ArrayList<String> changes = new ArrayList<>();
    private BigDecimal discount = BigDecimal.ZERO;

    public LocalDateTime getIssuedAt() { return issuedAt; }
    public List<Payment> getPayments() { return List.copyOf(payments); }
    public BigDecimal getDiscount() { return discount; }

    private BigDecimal subtotal() { return consultationCharge.add(roomCharge).add(otherCharges); }
    public BigDecimal calculateTotal() { return subtotal().subtract(discount); }
    public BigDecimal calculatePaidAmount() {
        BigDecimal paid = BigDecimal.ZERO;
        for (Payment payment : payments) paid = paid.add(payment.getAmount());
        return paid;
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
        BigDecimal amount = Checks.money(value);
        if (isFullyPaid() && discount.signum() == 0 && amount.compareTo(discount) != 0)
            throw new InvalidPaymentException("Paid bills cannot be changed");
        if (amount.add(calculatePaidAmount()).compareTo(subtotal()) > 0)
            throw new InvalidPaymentException("Discount exceeds remaining charges");
        discount = amount;
    }

    public void addPayment(Payment payment) throws InvalidPaymentException {
        if (!id.equals(payment.getBillId())
                || payment.getAmount().compareTo(calculateDueAmount()) > 0)
            throw new InvalidPaymentException("Wrong bill, duplicate payment or overpayment");
        for (Payment other : payments) {
            if (other.getID().equals(payment.getID())) throw new InvalidPaymentException("Duplicate payment");
        }
        payments.add(payment);
    }

    public void applyDiscount(BigDecimal value, String actor, boolean administrator) throws InvalidPaymentException {
        String account = Checks.text(actor, "Account ID");
        BigDecimal amount = Checks.money(value);
        if (!administrator && (amount.add(calculatePaidAmount()).compareTo(subtotal()) == 0 || isFullyPaid()))
            throw new InvalidPaymentException("Only an administrator can waive a bill or change a settled discount");
        BigDecimal old = discount;
        applyDiscount(amount);
        if (old.compareTo(discount) != 0)
            logChange("Discount " + old + " to " + discount + " BDT by " + account);
    }

    public void addPayment(Payment payment, String actor) throws InvalidPaymentException {
        String account = Checks.text(actor, "Account ID");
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
