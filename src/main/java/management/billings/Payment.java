package management.billings;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import interfaces.ID;
import static storage.Checks.*;

public class Payment implements ID, Serializable {
    private static final long serialVersionUID = 1L;
    private final String id;
    private final String billId;
    private final BigDecimal amount;
    private final Method method;

    public Payment(String id, String billId, BigDecimal amount, Method method) {
        this.id = text(id, "id");
        this.billId = text(billId, "billId");
        this.amount = money(amount);
        if (amount.signum() == 0) throw new IllegalArgumentException("Zero payment");
        this.method = Objects.requireNonNull(method);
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
