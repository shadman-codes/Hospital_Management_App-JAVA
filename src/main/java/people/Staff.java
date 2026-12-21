package people;

import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import static storage.Checks.*;
import management.Department;
import management.records.EmploymentStatus;

public abstract class Staff extends Person {
    private static final long serialVersionUID = 1L;

    protected Staff(String id, String name) {
        super(id, name);
    }

    private BigDecimal salary = BigDecimal.ZERO;
    private final LocalDate joiningDate = LocalDate.now();
    private Department department;
    private EmploymentStatus status = EmploymentStatus.ACTIVE;
    private String shift = "Unassigned";

    public BigDecimal getSalary() { return salary; }
    public void updateSalary(BigDecimal value) { salary = money(value); }
    public LocalDate getJoiningDate() { return joiningDate; }
    public Department getDepartment() { return department; }
    public void setDepartment(Department value) { department = Objects.requireNonNull(value); }
    public String getShift() { return shift; }
    public void setShift(String value) { shift = text(value, "shift"); }
    public EmploymentStatus getStatus() { return status; }
    public void setStatus(EmploymentStatus value) { status = Objects.requireNonNull(value); }
    public boolean isActive() { return status == EmploymentStatus.ACTIVE; }
}
