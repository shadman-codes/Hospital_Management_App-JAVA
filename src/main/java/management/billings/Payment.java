package management.billings;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import interfaces.ID;
import storage.Checks;

public class Payment implements ID, Serializable {
    private final String id;
    private final String billId;
    private final BigDecimal amount;
    private final Method method;

    public Payment(String id, String billId, BigDecimal amount, Method method) {
        this.id = Checks.text(id, "id");
        this.billId = Checks.text(billId, "billId");
        this.amount = Checks.money(amount);
        if (amount.signum() == 0) throw new IllegalArgumentException("Zero payment");
        this.method = Checks.required(method);
    }

    public String getID() { return id; }
    public String getBillId() { return billId; }
    public BigDecimal getAmount() { return amount; }
    public Method getMethod() { return method; }

    public enum Method { CASH, CARD, BKASH, NAGAD }
    private final LocalDateTime paymentDate = LocalDateTime.now();

    public LocalDateTime getPaymentDate() { return paymentDate; }
    public String getReceiptSummary() { return id + " " + method + " BDT " + amount; }
}
