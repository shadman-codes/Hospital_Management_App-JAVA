package people;

import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import static storage.Checks.*;
import management.records.Appointment;

public class Doctor extends Staff {
    private static final long serialVersionUID = 1L;
    private String specialization;
    private BigDecimal consultationFee;

    public Doctor(String id, String name, String specialization, BigDecimal consultationFee) {
        super(id, name);
        this.specialization = text(specialization, "specialization");
        this.consultationFee = money(consultationFee);
    }

    public String getSpecialization() { return specialization; }
    public BigDecimal getConsultationFee() { return consultationFee; }

    @Override
    public String getRole() { return "Doctor"; }

    private final ArrayList<Appointment> appointments = new ArrayList<>();

    public List<Appointment> getAppointments() { return List.copyOf(appointments); }

    public void addAppointment(Appointment appointment) {
        if (appointment.getDoctor() != this || appointments.contains(appointment))
            throw new IllegalArgumentException("Incorrect or duplicate appointment");
        appointments.add(appointment);
    }

    public void setSpecialization(String value) { specialization = text(value, "specialization"); }
    public void setConsultationFee(BigDecimal fee) { consultationFee = money(fee); }

    public boolean isAvailable(LocalDateTime time) { return isAvailable(time, 30); }

    public boolean isAvailable(LocalDateTime time, int minutes) {
        LocalDateTime end = time.plusMinutes(positive(minutes));
        return isActive() && time.isAfter(LocalDateTime.now())
                && appointments.stream().noneMatch(a -> a.overlaps(time, end));
    }
}
